package com.hospital.reports;

import com.hospital.appointment.Appointment;
import com.hospital.appointment.AppointmentService;
import com.hospital.appointment.AppointmentStatus;
import com.hospital.billing.BillingService;
import com.hospital.billing.Invoice;
import com.hospital.doctor.Doctor;
import com.hospital.doctor.DoctorReadOnlyService;
import com.hospital.patient.Patient;
import com.hospital.patient.PatientReadOnlyService;
import com.hospital.pharmacy.Medication;
import com.hospital.pharmacy.PharmacyService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Generates analytical hospital reports across operations, finance, pharmacy, and doctor workload (Member 4).
 */
public class ReportService {
    private final PatientReadOnlyService patientService;
    private final DoctorReadOnlyService doctorService;
    private final AppointmentService appointmentService;
    private final PharmacyService pharmacyService;
    private final BillingService billingService;

    public ReportService(PatientReadOnlyService patientService,
                         DoctorReadOnlyService doctorService,
                         AppointmentService appointmentService,
                         PharmacyService pharmacyService,
                         BillingService billingService) {
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.appointmentService = appointmentService;
        this.pharmacyService = pharmacyService;
        this.billingService = billingService;
    }

    public HospitalReport generateFinancialReport() {
        List<Invoice> invoices = billingService.findAll();
        double totalBilled = invoices.stream().mapToDouble(Invoice::getTotalAmount).sum();
        double totalCollected = invoices.stream().mapToDouble(Invoice::getAmountPaid).sum();
        double totalDiscounts = invoices.stream().mapToDouble(Invoice::getDiscountAmount).sum();
        double outstanding = billingService.getTotalOutstandingBalance();

        List<String> cols = List.of("Invoice ID", "Patient", "Subtotal (EGP)", "Discount (EGP)",
                "Total (EGP)", "Paid (EGP)", "Balance (EGP)", "Status");
        List<List<String>> rows = new ArrayList<>();
        for (Invoice inv : invoices) {
            String patientName = patientService.findById(inv.getPatientId())
                    .map(Patient::getFullName).orElse(inv.getPatientId());
            rows.add(List.of(
                    inv.getId(),
                    patientName,
                    String.format("%.2f", inv.getSubtotal()),
                    String.format("%.2f", inv.getDiscountAmount()),
                    String.format("%.2f", inv.getTotalAmount()),
                    String.format("%.2f", inv.getAmountPaid()),
                    String.format("%.2f", inv.getRemainingBalance()),
                    inv.getStatus().getDisplayName()
            ));
        }
        String summary = String.format(
                "Invoices: %d | Billed: %.2f EGP | Discounts: %.2f EGP | Collected: %.2f EGP | Outstanding: %.2f EGP",
                invoices.size(), totalBilled, totalDiscounts, totalCollected, outstanding);
        return new HospitalReport("Financial & Revenue Report", summary, cols, rows);
    }

    public HospitalReport generateDailyOperationsReport(LocalDate date) {
        LocalDate target = date == null ? LocalDate.now() : date;
        List<Appointment> appts = appointmentService.findByDate(target);
        long completed = appts.stream().filter(a -> a.getStatus() == AppointmentStatus.COMPLETED).count();
        long cancelled = appts.stream().filter(a -> a.getStatus() == AppointmentStatus.CANCELLED).count();
        long noShow = appts.stream().filter(a -> a.getStatus() == AppointmentStatus.NO_SHOW).count();

        List<String> cols = List.of("Appointment ID", "Time", "Patient", "Doctor", "Reason", "Status");
        List<List<String>> rows = new ArrayList<>();
        for (Appointment a : appts) {
            String pName = patientService.findById(a.getPatientId()).map(Patient::getFullName).orElse(a.getPatientId());
            String dName = doctorService.findDoctorById(a.getDoctorId()).map(Doctor::getFullName).orElse(a.getDoctorId());
            rows.add(List.of(
                    a.getId(),
                    a.getStartTime() + " - " + a.getEndTime(),
                    pName,
                    dName,
                    a.getReason(),
                    a.getStatus().getDisplayName()
            ));
        }
        String summary = String.format("Date: %s | Total: %d | Completed: %d | Cancelled: %d | No-Show: %d",
                target, appts.size(), completed, cancelled, noShow);
        return new HospitalReport("Daily Operations Report (" + target + ")", summary, cols, rows);
    }

    public HospitalReport generatePharmacyInventoryReport() {
        List<Medication> meds = pharmacyService.findAllMedications();
        long lowCount = meds.stream().filter(m -> m.isLowStock() || m.isOutOfStock()).count();
        double inventoryValue = meds.stream().mapToDouble(m -> m.getStockQuantity() * m.getUnitPrice()).sum();

        List<String> cols = List.of("Med ID", "Medication", "Category", "Stock", "Reorder Level",
                "Unit Price (EGP)", "Stock Value (EGP)", "Status");
        List<List<String>> rows = new ArrayList<>();
        for (Medication m : meds) {
            rows.add(List.of(
                    m.getId(),
                    m.getName(),
                    m.getCategory(),
                    m.getStockQuantity() + " " + m.getUnit(),
                    String.valueOf(m.getReorderThreshold()),
                    String.format("%.2f", m.getUnitPrice()),
                    String.format("%.2f", m.getStockQuantity() * m.getUnitPrice()),
                    m.getStockStatusLabel()
            ));
        }
        String summary = String.format("SKUs: %d | Low/Out-of-Stock Alerts: %d | Total Inventory Valuation: %.2f EGP",
                meds.size(), lowCount, inventoryValue);
        return new HospitalReport("Pharmacy Inventory & Stock Health Report", summary, cols, rows);
    }

    public HospitalReport generateDoctorWorkloadReport() {
        List<Doctor> doctors = doctorService.findAllDoctors();
        List<Appointment> allAppts = appointmentService.findAll();
        Map<String, List<Appointment>> byDoctor = allAppts.stream()
                .collect(Collectors.groupingBy(Appointment::getDoctorId));

        List<String> cols = List.of("Doctor ID", "Doctor", "Specialization", "Status",
                "Total Appts", "Completed", "Cancelled/No-Show", "Fee (EGP)");
        List<List<String>> rows = new ArrayList<>();
        for (Doctor d : doctors) {
            List<Appointment> list = byDoctor.getOrDefault(d.getId(), List.of());
            long done = list.stream().filter(a -> a.getStatus() == AppointmentStatus.COMPLETED).count();
            long missed = list.stream().filter(a ->
                    a.getStatus() == AppointmentStatus.CANCELLED || a.getStatus() == AppointmentStatus.NO_SHOW).count();
            rows.add(List.of(
                    d.getId(),
                    d.getFullName(),
                    d.getSpecialization(),
                    d.isActive() ? "Active" : "Inactive",
                    String.valueOf(list.size()),
                    String.valueOf(done),
                    String.valueOf(missed),
                    String.format("%.2f", d.getConsultationFee())
            ));
        }
        String summary = String.format("Total Doctors: %d | Active: %d | Total Appointments Tracked: %d",
                doctors.size(), doctorService.findActiveDoctors().size(), allAppts.size());
        return new HospitalReport("Doctor Workload & Utilization Report", summary, cols, rows);
    }
}
