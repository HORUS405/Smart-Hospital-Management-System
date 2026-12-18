package com.hospital;

import com.hospital.billing.Billable;
import com.hospital.billing.DiscountStrategy;
import com.hospital.billing.Invoice;
import com.hospital.billing.InvoiceDecorators;
import com.hospital.billing.InvoiceStatus;
import com.hospital.billing.PaymentStrategy;
import com.hospital.consultation.ConsultationRecord;
import com.hospital.consultation.LabTestRequest;
import com.hospital.core.ApplicationContext;
import com.hospital.dashboard.DashboardMetrics;
import com.hospital.exception.InvalidStateTransitionException;
import com.hospital.exception.ValidationException;
import com.hospital.pharmacy.DispenseRecord;
import com.hospital.reports.HospitalReport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Member 4 Unit Tests:
 * Decorator pattern invoice composition, Strategy pattern & LSP substitutability,
 * payment edge cases (negative/zero/overpayment), partial-to-paid transitions,
 * and Dashboard & Reports accuracy against persisted data.
 */
class Member4BillingDashboardReportsTest {

    @Test
    void decoratorPatternDynamicallyComposesChargesAndDiscount() {
        Billable bill = new InvoiceDecorators.BaseInvoiceBill();
        bill = new InvoiceDecorators.ConsultationFeeDecorator(bill, "Dr. Ahmed", 400.0);
        bill = new InvoiceDecorators.LabTestChargeDecorator(bill,
                List.of(new LabTestRequest("ECG", 200.0, "")));
        bill = new InvoiceDecorators.MedicationChargeDecorator(bill,
                List.of(new DispenseRecord("DSP-1", "RX-1", "APT-1", "PAT-1", "MED-1", "Panadol", 2, 50.0, "Pharm", LocalDateTime.now())));
        bill = new InvoiceDecorators.DiscountDecorator(bill, new DiscountStrategy.PercentageDiscountStrategy("Promo", 10));

        assertEquals(3, bill.getItems().size());
        assertEquals(700.0, bill.getSubtotal(), 0.01);
        assertEquals(70.0, bill.getDiscountAmount(), 0.01);
        assertEquals(630.0, bill.getTotal(), 0.01);
    }

    @Test
    void strategyPatternLspAndPaymentEdgeCases(@TempDir Path tempDir) {
        ApplicationContext ctx = new ApplicationContext(tempDir, true);
        ctx.getAuthService().login("accountant", "acc123");

        String docId = ctx.getDoctorService().findAllDoctors().get(0).getId(); // 450 EGP fee
        ConsultationRecord rec = ConsultationRecord.builder("APT-BILL-1", "PAT-1001", docId, "Checkup")
                .addLabTest(new LabTestRequest("Blood Panel", 150.0, ""))
                .build();
        rec.setId("CON-BILL-1");

        Invoice inv = ctx.getBillingService().generateInvoice(rec, new DiscountStrategy.InsuranceDiscountStrategy(20));
        // Subtotal = 450 + 150 = 600; 20% discount = 120; Total = 480
        assertEquals(600.0, inv.getSubtotal(), 0.01);
        assertEquals(120.0, inv.getDiscountAmount(), 0.01);
        assertEquals(480.0, inv.getTotalAmount(), 0.01);
        assertEquals(InvoiceStatus.UNPAID, inv.getStatus());

        // Edge cases: zero, negative, and overpayment rejected
        assertThrows(ValidationException.class, () ->
                ctx.getBillingService().recordPayment(inv.getId(), 0.0, new PaymentStrategy.CashPaymentStrategy(), ""));
        assertThrows(ValidationException.class, () ->
                ctx.getBillingService().recordPayment(inv.getId(), -50.0, new PaymentStrategy.CashPaymentStrategy(), ""));
        assertThrows(ValidationException.class, () ->
                ctx.getBillingService().recordPayment(inv.getId(), 500.0, new PaymentStrategy.CardPaymentStrategy(), "Overpay"));

        // Partial payment -> PARTIALLY_PAID
        Invoice partial = ctx.getBillingService().recordPayment(
                inv.getId(), 200.0, new PaymentStrategy.MobileWalletPaymentStrategy(), "INSTA-991");
        assertEquals(InvoiceStatus.PARTIALLY_PAID, partial.getStatus());
        assertEquals(280.0, partial.getRemainingBalance(), 0.01);

        // Final payment -> PAID
        Invoice paid = ctx.getBillingService().recordPayment(
                inv.getId(), 280.0, new PaymentStrategy.CardPaymentStrategy(), "VISA-1234");
        assertEquals(InvoiceStatus.PAID, paid.getStatus());
        assertEquals(0.0, paid.getRemainingBalance(), 0.01);
        assertEquals(2, paid.getPayments().size());

        // Cannot pay an already PAID invoice
        assertThrows(InvalidStateTransitionException.class, () ->
                ctx.getBillingService().recordPayment(inv.getId(), 10.0, new PaymentStrategy.CashPaymentStrategy(), ""));
    }

    @Test
    void dashboardMetricsAndReportsMatchPersistedData(@TempDir Path tempDir) {
        ApplicationContext ctx = new ApplicationContext(tempDir, true);
        ctx.getAuthService().login("admin", "admin123");

        DashboardMetrics metrics = ctx.getDashboardService().getLiveMetrics("All", true);
        assertEquals(ctx.getPatientService().findAll().size(), metrics.getTotalPatients());
        assertEquals(ctx.getAppointmentService().findByDate(LocalDate.now()).size(), metrics.getAppointmentsToday());
        assertEquals(ctx.getBillingService().getTotalRevenueCollected(), metrics.getTotalRevenue(), 0.01);
        assertTrue(metrics.getLowStockCount() >= 2, "Seeded low-stock medications should appear in dashboard alerts");

        HospitalReport fin = ctx.getReportService().generateFinancialReport();
        assertFalse(fin.getRows().isEmpty());
        assertTrue(fin.toCsv().contains("Invoice ID"));

        HospitalReport ops = ctx.getReportService().generateDailyOperationsReport(LocalDate.now());
        assertFalse(ops.getRows().isEmpty());

        HospitalReport pharm = ctx.getReportService().generatePharmacyInventoryReport();
        assertFalse(pharm.getRows().isEmpty());

        HospitalReport docReport = ctx.getReportService().generateDoctorWorkloadReport();
        assertEquals(ctx.getDoctorService().findAllDoctors().size(), docReport.getRows().size());
    }
}
