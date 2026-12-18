package com.hospital.core;

import com.hospital.appointment.Appointment;
import com.hospital.auth.Role;
import com.hospital.billing.DiscountStrategy;
import com.hospital.billing.Invoice;
import com.hospital.billing.PaymentStrategy;
import com.hospital.consultation.ConsultationFacade;
import com.hospital.consultation.LabTestRequest;
import com.hospital.consultation.VitalSigns;
import com.hospital.doctor.Department;
import com.hospital.doctor.Doctor;
import com.hospital.doctor.DoctorService;
import com.hospital.doctor.WorkingHours;
import com.hospital.patient.Patient;
import com.hospital.patient.PatientService;
import com.hospital.pharmacy.Medication;
import com.hospital.pharmacy.PrescriptionItem;
import com.hospital.queue.QueuePriority;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Seeds realistic initial hospital data on first launch so all 5 user roles,
 * scheduling, live queue, consultations, pharmacy inventory, billing, and analytics
 * are immediately ready for demonstration.
 */
public final class SampleDataSeeder {
    private SampleDataSeeder() {
    }

    public static void seed(ApplicationContext ctx,
                            PatientService rawPatientService,
                            DoctorService rawDoctorService) {
        // 1. Departments
        Department cardiology = rawDoctorService.createDepartment("Cardiology", "Heart and cardiovascular care");
        Department pediatrics = rawDoctorService.createDepartment("Pediatrics", "Infant, child, and adolescent healthcare");
        Department orthopedics = rawDoctorService.createDepartment("Orthopedics", "Musculoskeletal and sports injury clinic");
        Department internalMed = rawDoctorService.createDepartment("Internal Medicine", "General adult diagnosis and chronic care");
        Department dermatology = rawDoctorService.createDepartment("Dermatology", "Skin, hair, and allergy specialists");

        // 2. Doctors (all 7 days scheduled 08:00 - 20:00 for effortless testing on any day of the week)
        Map<DayOfWeek, WorkingHours> fullWeek = fullWeekSchedule(LocalTime.of(8, 0), LocalTime.of(20, 0));
        Map<DayOfWeek, WorkingHours> morningWeek = fullWeekSchedule(LocalTime.of(8, 0), LocalTime.of(16, 0));

        Doctor drAhmed = rawDoctorService.addDoctor("Dr. Ahmed El-Mansoury", cardiology.getId(),
                "Interventional Cardiology", "+20 100 223 4401", "ahmed.mansoury@alexhospital.eg",
                450.0, 30, fullWeek);
        Doctor drSalma = rawDoctorService.addDoctor("Dr. Salma Hassan", pediatrics.getId(),
                "Pediatric Medicine", "+20 100 223 4402", "salma.hassan@alexhospital.eg",
                350.0, 30, fullWeek);
        Doctor drKarim = rawDoctorService.addDoctor("Dr. Karim Youssef", orthopedics.getId(),
                "Orthopedic Surgery", "+20 100 223 4403", "karim.youssef@alexhospital.eg",
                500.0, 30, fullWeek);
        Doctor drNour = rawDoctorService.addDoctor("Dr. Nour El-Din", internalMed.getId(),
                "Internal Medicine", "+20 100 223 4404", "nour.eldin@alexhospital.eg",
                300.0, 30, morningWeek);
        Doctor drMona = rawDoctorService.addDoctor("Dr. Mona Abdelrahman", dermatology.getId(),
                "Clinical Dermatology", "+20 100 223 4405", "mona.abdelrahman@alexhospital.eg",
                380.0, 30, morningWeek);

        // 3. System Users (All 5 Roles)
        ctx.getAuthService().createUserAccount("admin", "admin123", "Eng. Youssef Admin", Role.ADMIN, null);
        ctx.getAuthService().createUserAccount("reception", "rec123", "Mariam Adel", Role.RECEPTIONIST, null);
        ctx.getAuthService().createUserAccount("doctor", "doc123", "Dr. Ahmed El-Mansoury", Role.DOCTOR, drAhmed.getId());
        ctx.getAuthService().createUserAccount("pharmacist", "pharm123", "Dr. Omar Pharmacy", Role.PHARMACIST, null);
        ctx.getAuthService().createUserAccount("accountant", "acc123", "Hana Mahmoud", Role.ACCOUNTANT, null);

        // Temporarily authenticate as admin during seeding so Facade/audit events have a valid actor
        ctx.getAuthService().login("admin", "admin123");

        // 4. Patients
        Patient p1 = rawPatientService.registerPatient("Tarek Ibrahim", "29805140201123",
                LocalDate.of(1998, 5, 14), "Male", "01011223344", "tarek@mail.com",
                "Smouha, Alexandria", "O+", "Penicillin", "01099887766");
        Patient p2 = rawPatientService.registerPatient("Nadia Mostafa", "28509200204455",
                LocalDate.of(1985, 9, 20), "Female", "01122334455", "nadia@mail.com",
                "Gleem, Alexandria", "A+", "None", "01188776655");
        Patient p3 = rawPatientService.registerPatient("Yassin Khaled", "31603120208899",
                LocalDate.of(2016, 3, 12), "Male", "01233445566", "khaled.family@mail.com",
                "Stanley, Alexandria", "B+", "Peanuts", "01277665544");
        Patient p4 = rawPatientService.registerPatient("Farida El-Sayed", "26211050203311",
                LocalDate.of(1962, 11, 5), "Female", "01544556677", "farida@mail.com",
                "Roushdy, Alexandria", "AB+", "Sulfa drugs", "01566554433");
        Patient p5 = rawPatientService.registerPatient("Omar Sherif", "29407180207722",
                LocalDate.of(1994, 7, 18), "Male", "01055667788", "omar.sherif@mail.com",
                "Louran, Alexandria", "O-", "None", "01044332211");
        Patient p6 = rawPatientService.registerPatient("Laila Tamer", "30101280209900",
                LocalDate.of(2001, 1, 28), "Female", "01166778899", "laila.tamer@mail.com",
                "Kafr Abdo, Alexandria", "A-", "Aspirin", "01133221100");

        // 5. Pharmacy Medications (including low-stock items for live alerts!)
        Medication m1 = ctx.getPharmacyService().addMedication("Augmentin 1g", "Amoxicillin / Clavulanate",
                "Antibiotic", 115.0, 45, 15, "Box");
        Medication m2 = ctx.getPharmacyService().addMedication("Panadol Extra", "Paracetamol 500mg",
                "Analgesic", 48.0, 120, 25, "Box");
        Medication m3 = ctx.getPharmacyService().addMedication("Concor 5mg", "Bisoprolol Fumarate",
                "Cardiovascular", 85.0, 8, 15, "Box"); // Low stock!
        Medication m4 = ctx.getPharmacyService().addMedication("Lipitor 20mg", "Atorvastatin",
                "Cardiovascular", 160.0, 32, 10, "Box");
        Medication m5 = ctx.getPharmacyService().addMedication("Ventolin Inhaler", "Salbutamol",
                "Respiratory", 95.0, 6, 12, "Inhaler"); // Low stock!
        Medication m6 = ctx.getPharmacyService().addMedication("Cataflam 50mg", "Diclofenac Potassium",
                "Anti-inflammatory", 55.0, 60, 15, "Box");
        Medication m7 = ctx.getPharmacyService().addMedication("Nexium 40mg", "Esomeprazole",
                "Gastrointestinal", 140.0, 28, 10, "Box");
        Medication m8 = ctx.getPharmacyService().addMedication("Zyrtec 10mg", "Cetirizine",
                "Antihistamine", 62.0, 40, 10, "Box");

        // 6. Appointments across recent days + today
        LocalDate today = LocalDate.now();
        Appointment pastAppt1 = ctx.getAppointmentService().bookAppointment(
                p1.getId(), drAhmed.getId(), today.minusDays(2), LocalTime.of(10, 0), "Chest tightness & ECG check");
        ctx.getAppointmentService().checkInAppointment(pastAppt1.getId());
        ConsultationFacade.ConsultationResult res1 = ctx.getConsultationFacade().completeConsultation(
                pastAppt1.getId(),
                new VitalSigns("138/88", 82, 36.8, 16, 98, 79.0),
                "Mild chest discomfort during exercise",
                "Stage 1 Hypertension - Stable",
                "Recommended low-sodium diet, daily BP monitoring, follow-up in 4 weeks.",
                List.of(new LabTestRequest("12-Lead ECG", 220.0, "Resting ECG"),
                        new LabTestRequest("Lipid Profile", 180.0, "Fasting 12 hours")),
                List.of(new PrescriptionItem(m3.getId(), m3.getName(), "5mg", "Once daily", 30, 1, m3.getUnitPrice()),
                        new PrescriptionItem(m4.getId(), m4.getName(), "20mg", "Once at night", 30, 1, m4.getUnitPrice())),
                today.plusDays(28)
        );
        // Dispense prescription 1 and pay invoice 1
        ctx.getPharmacyService().dispensePrescription(
                res1.getPrescription().getId(),
                Map.of(m3.getId(), 1, m4.getId(), 1),
                "Dispensed with dosage counseling"
        );
        Invoice inv1 = ctx.getBillingService().syncDispensedMedications(res1.getInvoiceId());
        ctx.getBillingService().recordPayment(inv1.getId(), inv1.getTotalAmount(),
                new PaymentStrategy.CardPaymentStrategy(), "VISA-8841");

        Appointment pastAppt2 = ctx.getAppointmentService().bookAppointment(
                p4.getId(), drKarim.getId(), today.minusDays(1), LocalTime.of(11, 30), "Chronic right knee pain");
        ctx.getAppointmentService().checkInAppointment(pastAppt2.getId());
        ConsultationFacade.ConsultationResult res2 = ctx.getConsultationFacade().completeConsultation(
                pastAppt2.getId(),
                new VitalSigns("126/80", 74, 36.7, 15, 99, 68.5),
                "Joint stiffness in morning",
                "Mild Knee Osteoarthritis",
                "Physiotherapy recommended twice weekly.",
                List.of(new LabTestRequest("Knee X-Ray (AP/Lateral)", 320.0, "Standing view")),
                List.of(new PrescriptionItem(m6.getId(), m6.getName(), "50mg", "Twice daily after meals", 7, 1, m6.getUnitPrice())),
                today.plusDays(14)
        );
        // Apply Senior Citizen Discount + partial payment on invoice 2
        ctx.getBillingService().applyDiscount(res2.getInvoiceId(), new DiscountStrategy.SeniorCitizenDiscountStrategy());
        ctx.getBillingService().recordPayment(res2.getInvoiceId(), 300.0,
                new PaymentStrategy.CashPaymentStrategy(), "Initial partial payment");

        // Today's appointments + Live Queue
        Appointment todayA1 = ctx.getAppointmentService().bookAppointment(
                p2.getId(), drAhmed.getId(), today, LocalTime.of(9, 0), "Annual cardiac checkup");
        ctx.getQueueService().checkInPatient(todayA1.getId(), QueuePriority.NORMAL);

        Appointment todayA2 = ctx.getAppointmentService().bookAppointment(
                p3.getId(), drSalma.getId(), today, LocalTime.of(9, 30), "High fever and cough");
        ctx.getQueueService().checkInPatient(todayA2.getId(), QueuePriority.URGENT);

        Appointment todayA3 = ctx.getAppointmentService().bookAppointment(
                p5.getId(), drKarim.getId(), today, LocalTime.of(10, 0), "Ankle sprain from football");
        var tok3 = ctx.getQueueService().checkInPatient(todayA3.getId(), QueuePriority.EMERGENCY);
        ctx.getQueueService().callNextPatient(drKarim.getId());
        ctx.getQueueService().startConsultation(tok3.getId());

        ctx.getAppointmentService().bookAppointment(
                p6.getId(), drNour.getId(), today, LocalTime.of(11, 0), "Persistent migraine & fatigue");
        ctx.getAppointmentService().bookAppointment(
                p1.getId(), drMona.getId(), today, LocalTime.of(12, 0), "Skin rash evaluation");

        // Clear session so the user starts at the Login screen
        ctx.getAuthService().logout();
    }

    private static Map<DayOfWeek, WorkingHours> fullWeekSchedule(LocalTime start, LocalTime end) {
        Map<DayOfWeek, WorkingHours> map = new EnumMap<>(DayOfWeek.class);
        for (DayOfWeek day : DayOfWeek.values()) {
            map.put(day, new WorkingHours(start, end));
        }
        return map;
    }
}
