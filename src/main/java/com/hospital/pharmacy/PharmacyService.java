package com.hospital.pharmacy;

import com.hospital.auth.UserSession;
import com.hospital.core.HospitalEventBus;
import com.hospital.exception.InsufficientStockException;
import com.hospital.exception.InvalidStateTransitionException;
import com.hospital.exception.ValidationException;
import com.hospital.persistence.Repository;
import com.hospital.util.HospitalEvent;
import com.hospital.util.IdGenerator;
import com.hospital.util.ValidationUtil;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Prescription & Pharmacy Inventory Management Service (Member 3).
 * Enforces stock validation, partial/full dispensing, rejection, automatic stock deduction,
 * low-stock alerts, and consistent sequential dispensing updates.
 */
public class PharmacyService implements DispensedItemProvider {
    private final Repository<Medication, String> medicationRepository;
    private final Repository<Prescription, String> prescriptionRepository;
    private final Repository<DispenseRecord, String> dispenseRepository;
    private final HospitalEventBus eventBus;
    private final UserSession session;

    public PharmacyService(Repository<Medication, String> medicationRepository,
                           Repository<Prescription, String> prescriptionRepository,
                           Repository<DispenseRecord, String> dispenseRepository,
                           HospitalEventBus eventBus,
                           UserSession session) {
        this.medicationRepository = medicationRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.dispenseRepository = dispenseRepository;
        this.eventBus = eventBus;
        this.session = session;
    }

    public Medication addMedication(String name, String genericName, String category,
                                    double unitPrice, int initialStock, int reorderThreshold, String unit) {
        String cleanName = ValidationUtil.requireNonBlank(name, "Medication name");
        String cleanGeneric = genericName == null ? "" : genericName.trim();
        String cleanCategory = ValidationUtil.requireNonBlank(category, "Category");
        ValidationUtil.requirePositive(unitPrice, "Unit price");
        if (initialStock < 0) {
            throw new ValidationException("Initial stock cannot be negative.");
        }
        if (reorderThreshold < 0) {
            throw new ValidationException("Reorder threshold cannot be negative.");
        }
        String cleanUnit = ValidationUtil.requireNonBlank(unit, "Unit");

        boolean duplicate = !medicationRepository.findBy(
                m -> m.getName() != null && m.getName().equalsIgnoreCase(cleanName)
        ).isEmpty();
        if (duplicate) {
            throw new ValidationException("Medication '" + cleanName + "' already exists in inventory.");
        }

        List<String> ids = medicationRepository.findAll().stream()
                .map(Medication::getId)
                .collect(Collectors.toList());
        String id = IdGenerator.nextId("MED", ids);

        Medication med = new Medication(id, cleanName, cleanGeneric, cleanCategory,
                unitPrice, initialStock, reorderThreshold, cleanUnit, true);
        return medicationRepository.save(med);
    }

    public Medication restockMedication(String medicationId, int addedQuantity) {
        ValidationUtil.requirePositiveInt(addedQuantity, "Restock quantity");
        Medication med = getMedicationByIdOrThrow(medicationId);
        med.setStockQuantity(med.getStockQuantity() + addedQuantity);
        Medication saved = medicationRepository.save(med);
        eventBus.publish(new HospitalEvent(
                HospitalEvent.Type.MEDICATION_DISPENSED,
                "Pharmacy",
                "Restocked " + saved.getName() + " (+" + addedQuantity + " " + saved.getUnit()
                        + ", total: " + saved.getStockQuantity() + ")",
                saved.getId(),
                session.getCurrentActorName()
        ));
        return saved;
    }

    public Prescription issuePrescription(String consultationId, String appointmentId,
                                          String patientId, String doctorId,
                                          List<PrescriptionItem> items) {
        ValidationUtil.requireNonBlank(patientId, "Patient ID");
        ValidationUtil.requireNonBlank(doctorId, "Doctor ID");
        if (items == null || items.isEmpty()) {
            throw new ValidationException("Prescription must contain at least one medication item.");
        }
        List<PrescriptionItem> validatedItems = new ArrayList<>();
        for (PrescriptionItem item : items) {
            Medication med = getMedicationByIdOrThrow(item.getMedicationId());
            ValidationUtil.requirePositiveInt(item.getPrescribedQuantity(), "Prescribed quantity");
            PrescriptionItem copy = new PrescriptionItem(
                    med.getId(),
                    med.getName(),
                    item.getDosage() == null || item.getDosage().isBlank() ? "As directed" : item.getDosage().trim(),
                    item.getFrequency() == null || item.getFrequency().isBlank() ? "Daily" : item.getFrequency().trim(),
                    Math.max(1, item.getDurationDays()),
                    item.getPrescribedQuantity(),
                    med.getUnitPrice()
            );
            validatedItems.add(copy);
        }

        List<String> ids = prescriptionRepository.findAll().stream()
                .map(Prescription::getId)
                .collect(Collectors.toList());
        String id = IdGenerator.nextId("RX", ids);

        Prescription prescription = new Prescription(
                id, consultationId, appointmentId, patientId, doctorId,
                validatedItems, PrescriptionStatus.PENDING, LocalDateTime.now()
        );
        Prescription saved = prescriptionRepository.save(prescription);
        eventBus.publish(new HospitalEvent(
                HospitalEvent.Type.PRESCRIPTION_ISSUED,
                "Pharmacy",
                "Issued prescription " + saved.getId() + " (" + validatedItems.size() + " medication(s))",
                saved.getId(),
                session.getCurrentActorName()
        ));
        return saved;
    }

    /**
     * Rollback helper used by ConsultationFacade if visit completion fails midway.
     */
    public void deletePrescription(String prescriptionId) {
        prescriptionRepository.deleteById(prescriptionId);
    }

    /**
     * Dispenses specified quantities (medicationId -> qtyToDispense) for a pending or partially dispensed prescription.
     * Validates all requested quantities against available stock BEFORE mutating inventory so failures are atomic.
     */
    public List<DispenseRecord> dispensePrescription(String prescriptionId,
                                                     Map<String, Integer> quantitiesByMedicationId,
                                                     String pharmacistNotes) {
        Prescription rx = getPrescriptionByIdOrThrow(prescriptionId);
        if (rx.getStatus() == PrescriptionStatus.DISPENSED || rx.getStatus() == PrescriptionStatus.REJECTED) {
            throw new InvalidStateTransitionException(
                    "Cannot dispense prescription " + rx.getId() + " with status: " + rx.getStatus().getDisplayName());
        }
        if (quantitiesByMedicationId == null || quantitiesByMedicationId.isEmpty()) {
            throw new ValidationException("Specify at least one medication quantity to dispense.");
        }

        // Phase 1: Validate all items & stock before mutating anything (all-or-nothing validation)
        boolean anyPositive = false;
        for (Map.Entry<String, Integer> entry : quantitiesByMedicationId.entrySet()) {
            String medId = entry.getKey();
            int qty = entry.getValue() == null ? 0 : entry.getValue();
            if (qty < 0) {
                throw new ValidationException("Dispense quantity cannot be negative.");
            }
            if (qty == 0) {
                continue;
            }
            anyPositive = true;
            PrescriptionItem item = rx.getItems().stream()
                    .filter(i -> medId.equals(i.getMedicationId()))
                    .findFirst()
                    .orElseThrow(() -> new ValidationException("Medication " + medId + " is not in prescription " + rx.getId()));
            if (qty > item.getRemainingQuantity()) {
                throw new ValidationException("Requested dispense quantity (" + qty + ") for "
                        + item.getMedicationName() + " exceeds remaining prescribed quantity ("
                        + item.getRemainingQuantity() + ").");
            }
            Medication med = getMedicationByIdOrThrow(medId);
            if (!med.isActive() || med.getStockQuantity() <= 0) {
                throw new InsufficientStockException("Medication '" + med.getName() + "' is currently out of stock.");
            }
            if (qty > med.getStockQuantity()) {
                throw new InsufficientStockException("Insufficient stock for '" + med.getName()
                        + "': requested " + qty + ", available " + med.getStockQuantity() + ".");
            }
        }
        if (!anyPositive) {
            throw new ValidationException("At least one medication must have a dispense quantity greater than zero.");
        }

        // Phase 2: Deduct stock, update prescription items, and record audit trail
        List<DispenseRecord> createdRecords = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : quantitiesByMedicationId.entrySet()) {
            int qty = entry.getValue() == null ? 0 : entry.getValue();
            if (qty <= 0) {
                continue;
            }
            String medId = entry.getKey();
            Medication med = getMedicationByIdOrThrow(medId);
            PrescriptionItem item = rx.getItems().stream()
                    .filter(i -> medId.equals(i.getMedicationId()))
                    .findFirst()
                    .orElseThrow();

            med.setStockQuantity(med.getStockQuantity() - qty);
            medicationRepository.save(med);

            item.setDispensedQuantity(item.getDispensedQuantity() + qty);

            List<String> recIds = dispenseRepository.findAll().stream()
                    .map(DispenseRecord::getId)
                    .collect(Collectors.toList());
            String recId = IdGenerator.nextId("DSP", recIds);
            DispenseRecord record = new DispenseRecord(
                    recId, rx.getId(), rx.getAppointmentId(), rx.getPatientId(),
                    med.getId(), med.getName(), qty, med.getUnitPrice(),
                    session.getCurrentActorName(), LocalDateTime.now()
            );
            createdRecords.add(dispenseRepository.save(record));

            if (med.isLowStock() || med.isOutOfStock()) {
                eventBus.publish(new HospitalEvent(
                        HospitalEvent.Type.LOW_STOCK_ALERT,
                        "Pharmacy",
                        "LOW STOCK ALERT: " + med.getName() + " has only " + med.getStockQuantity()
                                + " " + med.getUnit() + " remaining (threshold: " + med.getReorderThreshold() + ")",
                        med.getId(),
                        session.getCurrentActorName()
                ));
            }
        }

        boolean allFulfilled = rx.getItems().stream().allMatch(PrescriptionItem::isFullyDispensed);
        rx.setStatus(allFulfilled ? PrescriptionStatus.DISPENSED : PrescriptionStatus.PARTIALLY_DISPENSED);
        rx.setLastDispensedAt(LocalDateTime.now());
        if (pharmacistNotes != null && !pharmacistNotes.isBlank()) {
            rx.setPharmacistNotes(pharmacistNotes.trim());
        }
        prescriptionRepository.save(rx);

        eventBus.publish(new HospitalEvent(
                HospitalEvent.Type.MEDICATION_DISPENSED,
                "Pharmacy",
                "Dispensed prescription " + rx.getId() + " -> " + rx.getStatus().getDisplayName(),
                rx.getId(),
                session.getCurrentActorName()
        ));
        return createdRecords;
    }

    public Prescription rejectPrescription(String prescriptionId, String reason) {
        Prescription rx = getPrescriptionByIdOrThrow(prescriptionId);
        if (rx.getStatus() == PrescriptionStatus.DISPENSED) {
            throw new InvalidStateTransitionException("Cannot reject an already fully dispensed prescription.");
        }
        String cleanReason = ValidationUtil.requireNonBlank(reason, "Rejection reason");
        rx.setStatus(PrescriptionStatus.REJECTED);
        rx.setPharmacistNotes(cleanReason);
        Prescription saved = prescriptionRepository.save(rx);
        eventBus.publish(new HospitalEvent(
                HospitalEvent.Type.MEDICATION_DISPENSED,
                "Pharmacy",
                "Rejected prescription " + saved.getId() + ": " + cleanReason,
                saved.getId(),
                session.getCurrentActorName()
        ));
        return saved;
    }

    public Medication getMedicationByIdOrThrow(String medicationId) {
        return medicationRepository.findById(medicationId)
                .orElseThrow(() -> new ValidationException("Medication not found: " + medicationId));
    }

    public Prescription getPrescriptionByIdOrThrow(String prescriptionId) {
        return prescriptionRepository.findById(prescriptionId)
                .orElseThrow(() -> new ValidationException("Prescription not found: " + prescriptionId));
    }

    public List<Medication> findAllMedications() {
        return medicationRepository.findAll().stream()
                .sorted(Comparator.comparing(Medication::getName))
                .collect(Collectors.toList());
    }

    public List<Medication> searchMedications(String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        if (q.isEmpty()) {
            return findAllMedications();
        }
        return medicationRepository.findBy(m ->
                (m.getName() != null && m.getName().toLowerCase().contains(q))
                        || (m.getGenericName() != null && m.getGenericName().toLowerCase().contains(q))
                        || (m.getCategory() != null && m.getCategory().toLowerCase().contains(q))
                        || (m.getId() != null && m.getId().toLowerCase().contains(q))
        );
    }

    public List<Prescription> findAllPrescriptions() {
        return prescriptionRepository.findAll().stream()
                .sorted(Comparator.comparing(Prescription::getIssuedAt).reversed())
                .collect(Collectors.toList());
    }

    public List<Prescription> findPendingPrescriptions() {
        return prescriptionRepository.findBy(p ->
                p.getStatus() == PrescriptionStatus.PENDING
                        || p.getStatus() == PrescriptionStatus.PARTIALLY_DISPENSED
        ).stream().sorted(Comparator.comparing(Prescription::getIssuedAt).reversed())
                .collect(Collectors.toList());
    }

    public Optional<Prescription> findPrescriptionByAppointment(String appointmentId) {
        return prescriptionRepository.findBy(p -> appointmentId != null && appointmentId.equals(p.getAppointmentId()))
                .stream().findFirst();
    }

    @Override
    public List<DispenseRecord> findDispensedByAppointment(String appointmentId) {
        return dispenseRepository.findBy(d -> appointmentId != null && appointmentId.equals(d.getAppointmentId()));
    }

    @Override
    public List<Medication> findLowStockMedications() {
        return medicationRepository.findBy(m -> m.isLowStock() || m.isOutOfStock());
    }

    @Override
    public List<Medication> findOutOfStockMedications() {
        return medicationRepository.findBy(Medication::isOutOfStock);
    }
}
