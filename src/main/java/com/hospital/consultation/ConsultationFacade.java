package com.hospital.consultation;

import com.hospital.appointment.Appointment;
import com.hospital.appointment.AppointmentService;
import com.hospital.appointment.AppointmentStatus;
import com.hospital.auth.Permission;
import com.hospital.auth.PermissionChecker;
import com.hospital.auth.UserSession;
import com.hospital.core.HospitalEventBus;
import com.hospital.pharmacy.PharmacyService;
import com.hospital.pharmacy.Prescription;
import com.hospital.pharmacy.PrescriptionItem;
import com.hospital.queue.QueueService;
import com.hospital.queue.QueueStatus;
import com.hospital.queue.QueueToken;
import com.hospital.util.HospitalEvent;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Facade Pattern (Structural):
 * Provides a single unified workflow {@link #completeConsultation} that coordinates:
 * <ol>
 *     <li>Validating permissions and appointment state</li>
 *     <li>Building &amp; persisting the {@link ConsultationRecord} via {@link ConsultationRecord.Builder}</li>
 *     <li>Issuing a {@link Prescription} to {@link PharmacyService} (if medications were prescribed)</li>
 *     <li>Transitioning the {@link Appointment} to {@code COMPLETED} and closing the live {@link QueueToken}</li>
 *     <li>Triggering invoice creation via {@link InvoiceTrigger} (ISP)</li>
 * </ol>
 * If any step fails midway, previously completed steps are rolled back to maintain cross-module consistency.
 */
public class ConsultationFacade {
    private final ConsultationService consultationService;
    private final PharmacyService pharmacyService;
    private final AppointmentService appointmentService;
    private final QueueService queueService;
    private final InvoiceTrigger invoiceTrigger;
    private final HospitalEventBus eventBus;
    private final UserSession session;

    public ConsultationFacade(ConsultationService consultationService,
                              PharmacyService pharmacyService,
                              AppointmentService appointmentService,
                              QueueService queueService,
                              InvoiceTrigger invoiceTrigger,
                              HospitalEventBus eventBus,
                              UserSession session) {
        this.consultationService = consultationService;
        this.pharmacyService = pharmacyService;
        this.appointmentService = appointmentService;
        this.queueService = queueService;
        this.invoiceTrigger = invoiceTrigger;
        this.eventBus = eventBus;
        this.session = session;
    }

    public static class ConsultationResult {
        private final ConsultationRecord record;
        private final Prescription prescription;
        private final String invoiceId;

        public ConsultationResult(ConsultationRecord record, Prescription prescription, String invoiceId) {
            this.record = record;
            this.prescription = prescription;
            this.invoiceId = invoiceId;
        }

        public ConsultationRecord getRecord() {
            return record;
        }

        public Prescription getPrescription() {
            return prescription;
        }

        public String getInvoiceId() {
            return invoiceId;
        }
    }

    public ConsultationResult completeConsultation(String appointmentId,
                                                   VitalSigns vitalSigns,
                                                   String symptoms,
                                                   String diagnosis,
                                                   String clinicalNotes,
                                                   List<LabTestRequest> labTests,
                                                   List<PrescriptionItem> prescriptionItems,
                                                   LocalDate followUpDate) {
        PermissionChecker.requirePermission(session, Permission.CONDUCT_CONSULTATION, "complete a medical consultation");

        Appointment appointment = appointmentService.getByIdOrThrow(appointmentId);
        AppointmentStatus originalAppointmentStatus = appointment.getStatus();

        // Ensure appointment is in progress (auto-advance from CHECKED_IN if doctor opened workspace directly)
        if (appointment.getStatus() == AppointmentStatus.CHECKED_IN) {
            appointment = appointmentService.startConsultation(appointmentId);
        }

        Optional<QueueToken> activeToken = queueService.findActiveByAppointmentId(appointmentId);
        QueueStatus originalTokenStatus = activeToken.map(QueueToken::getStatus).orElse(null);

        ConsultationRecord savedRecord = null;
        Prescription issuedPrescription = null;
        boolean appointmentCompleted = false;
        boolean queueCompleted = false;

        try {
            // Step 1: Build & save ConsultationRecord (Builder pattern)
            ConsultationRecord record = ConsultationRecord.builder(
                            appointment.getId(),
                            appointment.getPatientId(),
                            appointment.getDoctorId(),
                            diagnosis)
                    .vitalSigns(vitalSigns)
                    .symptoms(symptoms)
                    .clinicalNotes(clinicalNotes)
                    .labTests(labTests)
                    .followUpDate(followUpDate)
                    .build();

            savedRecord = consultationService.saveRecord(record);

            // Step 2: Issue Prescription to Pharmacy (if items exist)
            if (prescriptionItems != null && !prescriptionItems.isEmpty()) {
                issuedPrescription = pharmacyService.issuePrescription(
                        savedRecord.getId(),
                        appointment.getId(),
                        appointment.getPatientId(),
                        appointment.getDoctorId(),
                        prescriptionItems
                );
                savedRecord.setPrescriptionId(issuedPrescription.getId());
                savedRecord = consultationService.saveRecord(savedRecord);
            }

            // Step 3: Complete Appointment & Queue Token
            appointmentService.completeAppointment(appointment.getId());
            appointmentCompleted = true;

            if (activeToken.isPresent()) {
                queueService.completeByAppointmentId(appointment.getId());
                queueCompleted = true;
            }

            // Step 4: Trigger Invoice Creation (ISP narrow interface)
            String invoiceId = invoiceTrigger.createInvoiceForConsultation(savedRecord);

            eventBus.publish(new HospitalEvent(
                    HospitalEvent.Type.CONSULTATION_COMPLETED,
                    "Consultation",
                    "Completed consultation " + savedRecord.getId() + " for appointment "
                            + appointment.getId() + " (Invoice: " + invoiceId + ")",
                    savedRecord.getId(),
                    session.getCurrentActorName()
            ));

            return new ConsultationResult(savedRecord, issuedPrescription, invoiceId);
        } catch (RuntimeException ex) {
            // Rollback previously executed steps so no partial/corrupt state remains
            if (queueCompleted && activeToken.isPresent() && originalTokenStatus != null) {
                try {
                    queueService.restoreStatus(activeToken.get().getId(), originalTokenStatus);
                } catch (RuntimeException ignored) {
                }
            }
            if (appointmentCompleted || appointment.getStatus() != originalAppointmentStatus) {
                try {
                    appointmentService.restoreStatus(appointmentId, originalAppointmentStatus);
                } catch (RuntimeException ignored) {
                }
            }
            if (issuedPrescription != null) {
                try {
                    pharmacyService.deletePrescription(issuedPrescription.getId());
                } catch (RuntimeException ignored) {
                }
            }
            if (savedRecord != null && savedRecord.getId() != null) {
                try {
                    consultationService.deleteRecord(savedRecord.getId());
                } catch (RuntimeException ignored) {
                }
            }
            throw ex;
        }
    }
}
