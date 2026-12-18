package com.hospital.billing;

import com.hospital.auth.UserSession;
import com.hospital.consultation.ConsultationRecord;
import com.hospital.consultation.InvoiceTrigger;
import com.hospital.core.HospitalEventBus;
import com.hospital.doctor.Doctor;
import com.hospital.doctor.DoctorReadOnlyService;
import com.hospital.exception.InvalidStateTransitionException;
import com.hospital.exception.ValidationException;
import com.hospital.persistence.Repository;
import com.hospital.pharmacy.DispenseRecord;
import com.hospital.pharmacy.DispensedItemProvider;
import com.hospital.util.HospitalEvent;
import com.hospital.util.IdGenerator;
import com.hospital.util.ValidationUtil;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Billing & Payments Service (Member 4).
 * Uses the Decorator pattern ({@link InvoiceDecorators}) to compose invoice charges dynamically
 * and the Strategy pattern ({@link DiscountStrategy}, {@link PaymentStrategy}) for discounts and payments.
 * Implements {@link InvoiceTrigger} (ISP) for {@link com.hospital.consultation.ConsultationFacade}.
 */
public class BillingService implements InvoiceTrigger {
    private final Repository<Invoice, String> invoiceRepository;
    private final DoctorReadOnlyService doctorService;
    private final DispensedItemProvider dispensedItemProvider;
    private final HospitalEventBus eventBus;
    private final UserSession session;

    public BillingService(Repository<Invoice, String> invoiceRepository,
                          DoctorReadOnlyService doctorService,
                          DispensedItemProvider dispensedItemProvider,
                          HospitalEventBus eventBus,
                          UserSession session) {
        this.invoiceRepository = invoiceRepository;
        this.doctorService = doctorService;
        this.dispensedItemProvider = dispensedItemProvider;
        this.eventBus = eventBus;
        this.session = session;
    }

    @Override
    public String createInvoiceForConsultation(ConsultationRecord record) {
        Invoice invoice = generateInvoice(record, new DiscountStrategy.NoDiscountStrategy());
        return invoice.getId();
    }

    public Invoice generateInvoice(ConsultationRecord record, DiscountStrategy discountStrategy) {
        ValidationUtil.requireNonNull(record, "Consultation record");
        Optional<Invoice> existing = findByAppointmentId(record.getAppointmentId());
        if (existing.isPresent()) {
            return existing.get();
        }

        Doctor doctor = doctorService.getDoctorByIdOrThrow(record.getDoctorId());
        List<DispenseRecord> dispensed = dispensedItemProvider.findDispensedByAppointment(record.getAppointmentId());

        // Assemble charges dynamically using the Decorator chain
        Billable bill = new InvoiceDecorators.BaseInvoiceBill();
        bill = new InvoiceDecorators.ConsultationFeeDecorator(bill, doctor.getFullName(), doctor.getConsultationFee());
        if (record.getLabTests() != null && !record.getLabTests().isEmpty()) {
            bill = new InvoiceDecorators.LabTestChargeDecorator(bill, record.getLabTests());
        }
        if (!dispensed.isEmpty()) {
            bill = new InvoiceDecorators.MedicationChargeDecorator(bill, dispensed);
        }
        bill = new InvoiceDecorators.DiscountDecorator(bill, discountStrategy);

        List<String> ids = invoiceRepository.findAll().stream()
                .map(Invoice::getId)
                .collect(Collectors.toList());
        String id = IdGenerator.nextId("INV", ids);

        Invoice invoice = new Invoice(
                id,
                record.getAppointmentId(),
                record.getId(),
                record.getPatientId(),
                record.getDoctorId(),
                bill.getItems(),
                bill.getSubtotal(),
                bill.getDiscountAmount(),
                bill.getDiscountLabel(),
                bill.getTotal(),
                LocalDateTime.now()
        );
        Invoice saved = invoiceRepository.save(invoice);
        eventBus.publish(new HospitalEvent(
                HospitalEvent.Type.INVOICE_CREATED,
                "Billing",
                "Generated invoice " + saved.getId() + " (Total: " + String.format("%.2f EGP", saved.getTotalAmount()) + ")",
                saved.getId(),
                session.getCurrentActorName()
        ));
        return saved;
    }

    /**
     * Synchronizes newly dispensed pharmacy medications onto an existing invoice
     * using the MedicationChargeDecorator.
     */
    public Invoice syncDispensedMedications(String invoiceId) {
        Invoice invoice = getByIdOrThrow(invoiceId);
        List<DispenseRecord> dispensed = dispensedItemProvider.findDispensedByAppointment(invoice.getAppointmentId());
        if (dispensed.isEmpty()) {
            return invoice;
        }
        // Keep non-medication items and rebuild medication items cleanly from dispensed records
        List<InvoiceItem> nonMedItems = invoice.getItems().stream()
                .filter(i -> !"Medication".equalsIgnoreCase(i.getCategory()))
                .collect(Collectors.toList());

        Billable base = new Billable() {
            @Override
            public List<InvoiceItem> getItems() {
                return nonMedItems;
            }

            @Override
            public double getSubtotal() {
                return nonMedItems.stream().mapToDouble(InvoiceItem::getLineTotal).sum();
            }

            @Override
            public double getDiscountAmount() {
                return 0.0;
            }

            @Override
            public String getDiscountLabel() {
                return invoice.getDiscountLabel();
            }
        };
        Billable decorated = new InvoiceDecorators.MedicationChargeDecorator(base, dispensed);
        double newSubtotal = decorated.getSubtotal();
        double discountRatio = invoice.getSubtotal() > 0 ? (invoice.getDiscountAmount() / invoice.getSubtotal()) : 0.0;
        double newDiscount = newSubtotal * discountRatio;

        invoice.setItems(decorated.getItems());
        invoice.setSubtotal(newSubtotal);
        invoice.setDiscountAmount(newDiscount);
        invoice.setTotalAmount(Math.max(0.0, newSubtotal - newDiscount));
        invoice.recalculateStatus();
        return invoiceRepository.save(invoice);
    }

    public Invoice applyDiscount(String invoiceId, DiscountStrategy discountStrategy) {
        Invoice invoice = getByIdOrThrow(invoiceId);
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new InvalidStateTransitionException("Cannot modify discount on a fully paid invoice.");
        }
        DiscountStrategy strategy = discountStrategy != null
                ? discountStrategy
                : new DiscountStrategy.NoDiscountStrategy();

        double discount = Math.min(invoice.getSubtotal(), Math.max(0.0, strategy.calculateDiscount(invoice.getSubtotal())));
        double newTotal = Math.max(0.0, invoice.getSubtotal() - discount);
        if (newTotal + 0.009 < invoice.getAmountPaid()) {
            throw new ValidationException("Discount would reduce invoice total below the amount already paid.");
        }

        invoice.setDiscountAmount(discount);
        invoice.setDiscountLabel(strategy.getName());
        invoice.setTotalAmount(newTotal);
        invoice.recalculateStatus();
        return invoiceRepository.save(invoice);
    }

    public Invoice recordPayment(String invoiceId, double amount, PaymentStrategy paymentStrategy, String referenceNote) {
        Invoice invoice = getByIdOrThrow(invoiceId);
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new InvalidStateTransitionException("Invoice " + invoice.getId() + " is already fully paid.");
        }
        ValidationUtil.requirePositive(amount, "Payment amount");
        double remaining = invoice.getRemainingBalance();
        if (amount > remaining + 0.01) {
            throw new ValidationException(String.format(
                    "Overpayment rejected: payment (%.2f EGP) exceeds remaining balance (%.2f EGP).",
                    amount, remaining));
        }

        PaymentStrategy strategy = paymentStrategy != null
                ? paymentStrategy
                : new PaymentStrategy.CashPaymentStrategy();
        String normalizedRef = strategy.processPayment(amount, referenceNote);

        String paymentId = "PAY-" + (invoice.getPayments().size() + 1);
        PaymentRecord payment = new PaymentRecord(
                paymentId,
                invoice.getId(),
                Math.round(amount * 100.0) / 100.0,
                strategy.getMethodName(),
                normalizedRef,
                session.getCurrentActorName(),
                LocalDateTime.now()
        );
        invoice.getPayments().add(payment);
        invoice.setAmountPaid(invoice.getAmountPaid() + payment.getAmount());
        invoice.recalculateStatus();

        Invoice saved = invoiceRepository.save(invoice);
        eventBus.publish(new HospitalEvent(
                HospitalEvent.Type.PAYMENT_RECORDED,
                "Billing",
                String.format("Recorded %.2f EGP (%s) on %s -> %s",
                        payment.getAmount(), strategy.getMethodName(),
                        saved.getId(), saved.getStatus().getDisplayName()),
                saved.getId(),
                session.getCurrentActorName()
        ));
        return saved;
    }

    public Invoice getByIdOrThrow(String invoiceId) {
        return invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ValidationException("Invoice not found: " + invoiceId));
    }

    public Optional<Invoice> findByAppointmentId(String appointmentId) {
        return invoiceRepository.findBy(i -> appointmentId != null && appointmentId.equals(i.getAppointmentId()))
                .stream().findFirst();
    }

    public List<Invoice> findAll() {
        return invoiceRepository.findAll().stream()
                .sorted(Comparator.comparing(Invoice::getCreatedAt).reversed())
                .collect(Collectors.toList());
    }

    public List<Invoice> findByStatus(InvoiceStatus status) {
        return invoiceRepository.findBy(i -> i.getStatus() == status);
    }

    public double getTotalRevenueCollected() {
        return invoiceRepository.findAll().stream()
                .mapToDouble(Invoice::getAmountPaid)
                .sum();
    }

    public double getTotalOutstandingBalance() {
        return invoiceRepository.findAll().stream()
                .mapToDouble(Invoice::getRemainingBalance)
                .sum();
    }
}
