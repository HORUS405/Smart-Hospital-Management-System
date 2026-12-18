package com.hospital;

import com.hospital.appointment.Appointment;
import com.hospital.appointment.AppointmentStatus;
import com.hospital.consultation.ConsultationFacade;
import com.hospital.consultation.ConsultationRecord;
import com.hospital.consultation.InvoiceTrigger;
import com.hospital.consultation.LabTestRequest;
import com.hospital.consultation.VitalSigns;
import com.hospital.core.ApplicationContext;
import com.hospital.doctor.Doctor;
import com.hospital.exception.InsufficientStockException;
import com.hospital.patient.Patient;
import com.hospital.pharmacy.Medication;
import com.hospital.pharmacy.Prescription;
import com.hospital.pharmacy.PrescriptionItem;
import com.hospital.pharmacy.PrescriptionStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Member 3 Unit Tests:
 * Builder pattern, ConsultationFacade coordination & rollback on midway failure,
 * Pharmacy partial/full dispensing, sequential stock consistency, and InsufficientStockException.
 */
class Member3ConsultationPharmacyTest {

    @Test
    void builderAndFacadeCoordinateConsultationPrescriptionAppointmentAndInvoice(@TempDir Path tempDir) {
        ApplicationContext ctx = new ApplicationContext(tempDir, true);
        ctx.getAuthService().login("admin", "admin123");

        Patient p = ctx.getPatientService().findAll().get(0);
        Doctor d = ctx.getDoctorService().findAllDoctors().get(0);
        Medication med = ctx.getPharmacyService().findAllMedications().get(0);

        Appointment appt = ctx.getAppointmentService().bookAppointment(
                p.getId(), d.getId(), LocalDate.now().plusDays(2), LocalTime.of(15, 0), "Flu symptoms");
        ctx.getAppointmentService().checkInAppointment(appt.getId());

        ConsultationFacade.ConsultationResult result = ctx.getConsultationFacade().completeConsultation(
                appt.getId(),
                new VitalSigns("118/76", 78, 37.9, 17, 98, 70.0),
                "Fever and sore throat",
                "Acute Viral Pharyngitis",
                "Rest and fluids",
                List.of(new LabTestRequest("CBC Blood Test", 150.0, "Routine")),
                List.of(new PrescriptionItem(med.getId(), med.getName(), "500mg", "Twice daily", 5, 2, med.getUnitPrice())),
                LocalDate.now().plusDays(7)
        );

        assertNotNull(result.getRecord().getId());
        assertNotNull(result.getPrescription());
        assertNotNull(result.getInvoiceId());
        assertEquals(AppointmentStatus.COMPLETED, ctx.getAppointmentService().getByIdOrThrow(appt.getId()).getStatus());
        assertTrue(ctx.getBillingService().findByAppointmentId(appt.getId()).isPresent());
    }

    @Test
    void consultationFacadeRollsBackWhenMidwayStepFails(@TempDir Path tempDir) {
        ApplicationContext ctx = new ApplicationContext(tempDir, true);
        ctx.getAuthService().login("admin", "admin123");

        Patient p = ctx.getPatientService().findAll().get(0);
        Doctor d = ctx.getDoctorService().findAllDoctors().get(0);
        Medication med = ctx.getPharmacyService().findAllMedications().get(0);

        Appointment appt = ctx.getAppointmentService().bookAppointment(
                p.getId(), d.getId(), LocalDate.now().plusDays(6), LocalTime.of(10, 0), "Rollback test");
        ctx.getAppointmentService().checkInAppointment(appt.getId());

        // Inject a failing InvoiceTrigger to simulate a midway failure
        InvoiceTrigger failingTrigger = record -> {
            throw new RuntimeException("Simulated billing outage");
        };
        ConsultationFacade facadeWithFailure = new ConsultationFacade(
                ctx.getConsultationService(), ctx.getPharmacyService(),
                ctx.getAppointmentService(), ctx.getQueueService(),
                failingTrigger, ctx.getEventBus(), ctx.getSession()
        );

        int consultationsBefore = ctx.getConsultationService().findAll().size();
        int prescriptionsBefore = ctx.getPharmacyService().findAllPrescriptions().size();

        assertThrows(RuntimeException.class, () ->
                facadeWithFailure.completeConsultation(
                        appt.getId(), null, "Symptoms", "Diagnosis", "Notes",
                        List.of(),
                        List.of(new PrescriptionItem(med.getId(), med.getName(), "10mg", "Daily", 3, 1, med.getUnitPrice())),
                        null
                ));

        // Verify complete rollback across all modules
        assertEquals(consultationsBefore, ctx.getConsultationService().findAll().size());
        assertEquals(prescriptionsBefore, ctx.getPharmacyService().findAllPrescriptions().size());
        assertEquals(AppointmentStatus.CHECKED_IN, ctx.getAppointmentService().getByIdOrThrow(appt.getId()).getStatus());
    }

    @Test
    void pharmacyPartialDispensingSequentialConsistencyAndInsufficientStock(@TempDir Path tempDir) {
        ApplicationContext ctx = new ApplicationContext(tempDir, true);
        ctx.getAuthService().login("pharmacist", "pharm123");

        Medication med = ctx.getPharmacyService().addMedication(
                "TestMed 100", "GenericX", "Test", 50.0, 5, 3, "Box");

        Prescription rx = ctx.getPharmacyService().issuePrescription(
                "CON-TEST", "APT-TEST", "PAT-1001", "DOC-1001",
                List.of(new PrescriptionItem(med.getId(), med.getName(), "100mg", "Daily", 5, 4, 50.0)));

        // Exceeding stock (5 available, trying to dispense 6 -> ValidationException or InsufficientStock)
        Prescription rxTooLarge = ctx.getPharmacyService().issuePrescription(
                "CON-TEST2", "APT-TEST2", "PAT-1001", "DOC-1001",
                List.of(new PrescriptionItem(med.getId(), med.getName(), "100mg", "Daily", 10, 8, 50.0)));
        assertThrows(InsufficientStockException.class, () ->
                ctx.getPharmacyService().dispensePrescription(rxTooLarge.getId(), Map.of(med.getId(), 6), "Too much"));
        assertEquals(5, ctx.getPharmacyService().getMedicationByIdOrThrow(med.getId()).getStockQuantity(),
                "Stock must remain untouched after failed dispense");

        // Partial fulfillment: dispense 2 of 4
        ctx.getPharmacyService().dispensePrescription(rx.getId(), Map.of(med.getId(), 2), "Partial 1");
        assertEquals(3, ctx.getPharmacyService().getMedicationByIdOrThrow(med.getId()).getStockQuantity());
        assertEquals(PrescriptionStatus.PARTIALLY_DISPENSED,
                ctx.getPharmacyService().getPrescriptionByIdOrThrow(rx.getId()).getStatus());

        // Second sequential dispense: remaining 2 of 4 -> DISPENSED and stock drops to 1 (LOW STOCK)
        ctx.getPharmacyService().dispensePrescription(rx.getId(), Map.of(med.getId(), 2), "Completed");
        Medication after = ctx.getPharmacyService().getMedicationByIdOrThrow(med.getId());
        assertEquals(1, after.getStockQuantity());
        assertTrue(after.isLowStock());
        assertEquals(PrescriptionStatus.DISPENSED,
                ctx.getPharmacyService().getPrescriptionByIdOrThrow(rx.getId()).getStatus());
    }

    @Test
    void consultationRecordBuilderValidatesRequiredFields() {
        ConsultationRecord rec = ConsultationRecord.builder("APT-1", "PAT-1", "DOC-1", "Migraine")
                .symptoms("Headache")
                .clinicalNotes("Avoid bright light")
                .addLabTest(new LabTestRequest("MRI", 900.0, "Brain"))
                .build();
        assertEquals("Migraine", rec.getDiagnosis());
        assertEquals(900.0, rec.getTotalLabTestFees(), 0.01);
    }
}
