package com.hospital;

import com.hospital.appointment.Appointment;
import com.hospital.appointment.AppointmentStatus;
import com.hospital.core.ApplicationContext;
import com.hospital.doctor.Doctor;
import com.hospital.exception.InvalidStateTransitionException;
import com.hospital.exception.ValidationException;
import com.hospital.patient.Patient;
import com.hospital.queue.QueuePriority;
import com.hospital.queue.QueueStatus;
import com.hospital.queue.QueueToken;
import com.hospital.util.HospitalEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Member 2 Unit Tests:
 * Appointment scheduling rules, State pattern transitions, Observer notifications,
 * and Live Patient Queue priority ordering & non-responding patient handling.
 */
class Member2AppointmentQueueTest {

    @Test
    void bookingRejectsNonexistentPatientInactiveDoctorOutsideHoursAndDoubleBooking(@TempDir Path tempDir) {
        ApplicationContext ctx = new ApplicationContext(tempDir, true);
        ctx.getAuthService().login("admin", "admin123");

        Patient patient = ctx.getPatientService().findAll().get(0);
        Doctor doctor = ctx.getDoctorService().findAllDoctors().get(0);
        LocalDate nextWeek = LocalDate.now().plusDays(5);

        // Nonexistent patient
        assertThrows(ValidationException.class, () ->
                ctx.getAppointmentService().bookAppointment("PAT-9999", doctor.getId(), nextWeek, LocalTime.of(10, 0), "Checkup"));

        // Outside working hours (03:00 AM)
        assertThrows(ValidationException.class, () ->
                ctx.getAppointmentService().bookAppointment(patient.getId(), doctor.getId(), nextWeek, LocalTime.of(3, 0), "Checkup"));

        // Valid booking
        Appointment booked = ctx.getAppointmentService().bookAppointment(
                patient.getId(), doctor.getId(), nextWeek, LocalTime.of(10, 0), "Routine follow-up");
        assertEquals(AppointmentStatus.BOOKED, booked.getStatus());

        // Double-booking overlapping slot (10:15 overlaps 10:00-10:30)
        assertThrows(ValidationException.class, () ->
                ctx.getAppointmentService().bookAppointment(patient.getId(), doctor.getId(), nextWeek, LocalTime.of(10, 15), "Overlap"));

        // Inactive doctor
        ctx.getDoctorService().setDoctorActive(doctor.getId(), false);
        assertThrows(ValidationException.class, () ->
                ctx.getAppointmentService().bookAppointment(patient.getId(), doctor.getId(), nextWeek, LocalTime.of(11, 0), "Inactive doc"));
    }

    @Test
    void statePatternEnforcesValidAndInvalidLifecycleTransitions(@TempDir Path tempDir) {
        ApplicationContext ctx = new ApplicationContext(tempDir, true);
        ctx.getAuthService().login("admin", "admin123");

        Patient p = ctx.getPatientService().findAll().get(0);
        Doctor d = ctx.getDoctorService().findAllDoctors().get(0);
        Appointment appt = ctx.getAppointmentService().bookAppointment(
                p.getId(), d.getId(), LocalDate.now().plusDays(3), LocalTime.of(14, 0), "Checkup");

        // Cannot complete directly from BOOKED
        assertThrows(InvalidStateTransitionException.class, () ->
                ctx.getAppointmentService().completeAppointment(appt.getId()));

        // Valid lifecycle: BOOKED -> CHECKED_IN -> IN_PROGRESS -> COMPLETED
        ctx.getAppointmentService().checkInAppointment(appt.getId());
        ctx.getAppointmentService().startConsultation(appt.getId());
        Appointment completed = ctx.getAppointmentService().completeAppointment(appt.getId());
        assertEquals(AppointmentStatus.COMPLETED, completed.getStatus());

        // Cannot cancel a COMPLETED appointment
        assertThrows(InvalidStateTransitionException.class, () ->
                ctx.getAppointmentService().cancelAppointment(appt.getId(), "Too late"));
    }

    @Test
    void observerNotifiesAndQueueEnforcesPriorityAndNonRespondingEscalation(@TempDir Path tempDir) {
        ApplicationContext ctx = new ApplicationContext(tempDir, true);
        ctx.getAuthService().login("reception", "rec123");

        List<HospitalEvent> received = new ArrayList<>();
        ctx.getEventBus().subscribe(received::add);

        List<Patient> patients = ctx.getPatientService().findAll();
        Doctor doctor = ctx.getDoctorService().findAllDoctors().get(4); // Dr. Mona (no active queue tokens from seed)
        LocalDate day = LocalDate.now().plusDays(4);

        Appointment aNormal = ctx.getAppointmentService().bookAppointment(patients.get(0).getId(), doctor.getId(), day, LocalTime.of(9, 0), "Normal");
        Appointment aEmergency = ctx.getAppointmentService().bookAppointment(patients.get(1).getId(), doctor.getId(), day, LocalTime.of(9, 30), "Emergency");

        QueueToken tNormal = ctx.getQueueService().checkInPatient(aNormal.getId(), QueuePriority.NORMAL);
        QueueToken tEmergency = ctx.getQueueService().checkInPatient(aEmergency.getId(), QueuePriority.EMERGENCY);

        assertFalse(received.isEmpty(), "Observer should receive appointment & queue events");

        // Emergency patient must be called before Normal patient despite checking in later
        QueueToken calledFirst = ctx.getQueueService().callNextPatient(doctor.getId());
        assertEquals(tEmergency.getId(), calledFirst.getId());
        assertEquals(QueueStatus.CALLED, calledFirst.getStatus());

        // Non-responding escalation: attempt 2 -> still CALLED, attempt 3 -> NO_SHOW
        QueueToken recall2 = ctx.getQueueService().handleNonRespondingPatient(calledFirst.getId(), false);
        assertEquals(QueueStatus.CALLED, recall2.getStatus());
        assertEquals(2, recall2.getCallAttempts());

        QueueToken recall3 = ctx.getQueueService().handleNonRespondingPatient(calledFirst.getId(), false);
        assertEquals(QueueStatus.CALLED, recall3.getStatus());
        assertEquals(3, recall3.getCallAttempts());

        QueueToken noShow = ctx.getQueueService().handleNonRespondingPatient(calledFirst.getId(), false);
        assertEquals(QueueStatus.NO_SHOW, noShow.getStatus());
        assertEquals(AppointmentStatus.NO_SHOW, ctx.getAppointmentService().getByIdOrThrow(aEmergency.getId()).getStatus());

        // Next call gets Normal token
        QueueToken calledSecond = ctx.getQueueService().callNextPatient(doctor.getId());
        assertEquals(tNormal.getId(), calledSecond.getId());
    }
}
