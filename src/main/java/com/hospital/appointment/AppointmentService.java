package com.hospital.appointment;

import com.hospital.auth.UserSession;
import com.hospital.core.HospitalEventBus;
import com.hospital.doctor.Doctor;
import com.hospital.doctor.DoctorReadOnlyService;
import com.hospital.doctor.WorkingHours;
import com.hospital.exception.InvalidStateTransitionException;
import com.hospital.exception.ValidationException;
import com.hospital.patient.Patient;
import com.hospital.patient.PatientReadOnlyService;
import com.hospital.persistence.Repository;
import com.hospital.util.HospitalEvent;
import com.hospital.util.IdGenerator;
import com.hospital.util.ValidationUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Appointment Scheduling & Lifecycle Service (Member 2).
 * Uses State pattern for status transitions and Observer pattern ({@link HospitalEventBus})
 * to broadcast scheduling updates.
 */
public class AppointmentService {
    private final Repository<Appointment, String> appointmentRepository;
    private final PatientReadOnlyService patientService;
    private final DoctorReadOnlyService doctorService;
    private final HospitalEventBus eventBus;
    private final UserSession session;

    public AppointmentService(Repository<Appointment, String> appointmentRepository,
                              PatientReadOnlyService patientService,
                              DoctorReadOnlyService doctorService,
                              HospitalEventBus eventBus,
                              UserSession session) {
        this.appointmentRepository = appointmentRepository;
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.eventBus = eventBus;
        this.session = session;
    }

    public Appointment bookAppointment(String patientId, String doctorId, LocalDate date,
                                       LocalTime startTime, String reason) {
        Patient patient = patientService.getByIdOrThrow(patientId);
        Doctor doctor = doctorService.getDoctorByIdOrThrow(doctorId);
        if (!doctor.isActive()) {
            throw new ValidationException("Cannot book appointment: Dr. " + doctor.getFullName() + " is currently inactive.");
        }
        ValidationUtil.requireNonNull(date, "Appointment date");
        ValidationUtil.requireNonNull(startTime, "Appointment start time");
        String cleanReason = ValidationUtil.requireNonBlank(reason, "Visit reason");

        LocalTime endTime = startTime.plusMinutes(doctor.getSlotDurationMinutes());
        validateDoctorAvailability(doctor, date, startTime, endTime, null);

        List<String> ids = appointmentRepository.findAll().stream()
                .map(Appointment::getId)
                .collect(Collectors.toList());
        String id = IdGenerator.nextId("APT", ids);

        Appointment appointment = new Appointment(
                id, patient.getId(), doctor.getId(), doctor.getDepartmentId(),
                date, startTime, endTime, cleanReason, AppointmentStatus.BOOKED, "", LocalDateTime.now()
        );
        Appointment saved = appointmentRepository.save(appointment);
        eventBus.publish(new HospitalEvent(
                HospitalEvent.Type.APPOINTMENT_BOOKED,
                "Appointments",
                "Booked " + saved.getId() + " for " + patient.getFullName() + " with " + doctor.getFullName()
                        + " on " + date + " at " + startTime,
                saved.getId(),
                session.getCurrentActorName()
        ));
        return saved;
    }

    public Appointment rescheduleAppointment(String appointmentId, LocalDate newDate, LocalTime newStartTime) {
        Appointment appointment = getByIdOrThrow(appointmentId);
        if (!appointment.resolveState().canReschedule()) {
            throw new InvalidStateTransitionException(
                    "Cannot reschedule appointment in status: " + appointment.getStatus().getDisplayName());
        }
        Doctor doctor = doctorService.getDoctorByIdOrThrow(appointment.getDoctorId());
        if (!doctor.isActive()) {
            throw new ValidationException("Cannot reschedule: doctor is inactive.");
        }
        ValidationUtil.requireNonNull(newDate, "New date");
        ValidationUtil.requireNonNull(newStartTime, "New start time");
        LocalTime newEndTime = newStartTime.plusMinutes(doctor.getSlotDurationMinutes());

        validateDoctorAvailability(doctor, newDate, newStartTime, newEndTime, appointment.getId());

        appointment.setDate(newDate);
        appointment.setStartTime(newStartTime);
        appointment.setEndTime(newEndTime);
        Appointment saved = appointmentRepository.save(appointment);
        eventBus.publish(new HospitalEvent(
                HospitalEvent.Type.APPOINTMENT_UPDATED,
                "Appointments",
                "Rescheduled " + saved.getId() + " to " + newDate + " " + newStartTime,
                saved.getId(),
                session.getCurrentActorName()
        ));
        return saved;
    }

    public Appointment checkInAppointment(String appointmentId) {
        Appointment appointment = getByIdOrThrow(appointmentId);
        appointment.checkIn();
        Appointment saved = appointmentRepository.save(appointment);
        publishStatusChange(saved, "Checked in");
        return saved;
    }

    public Appointment startConsultation(String appointmentId) {
        Appointment appointment = getByIdOrThrow(appointmentId);
        appointment.startConsultation();
        Appointment saved = appointmentRepository.save(appointment);
        publishStatusChange(saved, "Started consultation for");
        return saved;
    }

    public Appointment completeAppointment(String appointmentId) {
        Appointment appointment = getByIdOrThrow(appointmentId);
        appointment.complete();
        Appointment saved = appointmentRepository.save(appointment);
        publishStatusChange(saved, "Completed");
        return saved;
    }

    public Appointment cancelAppointment(String appointmentId, String cancellationNote) {
        Appointment appointment = getByIdOrThrow(appointmentId);
        appointment.cancel();
        if (cancellationNote != null && !cancellationNote.isBlank()) {
            appointment.setNotes(cancellationNote.trim());
        }
        Appointment saved = appointmentRepository.save(appointment);
        eventBus.publish(new HospitalEvent(
                HospitalEvent.Type.APPOINTMENT_CANCELLED,
                "Appointments",
                "Cancelled appointment " + saved.getId(),
                saved.getId(),
                session.getCurrentActorName()
        ));
        return saved;
    }

    public Appointment markNoShow(String appointmentId) {
        Appointment appointment = getByIdOrThrow(appointmentId);
        appointment.markNoShow();
        Appointment saved = appointmentRepository.save(appointment);
        publishStatusChange(saved, "Marked no-show for");
        return saved;
    }

    /**
     * Used by ConsultationFacade rollback if a multi-step visit completion fails midway.
     */
    public Appointment restoreStatus(String appointmentId, AppointmentStatus previousStatus) {
        Appointment appointment = getByIdOrThrow(appointmentId);
        appointment.setStatus(previousStatus);
        return appointmentRepository.save(appointment);
    }

    public List<LocalTime> getAvailableSlots(String doctorId, LocalDate date) {
        Doctor doctor = doctorService.getDoctorByIdOrThrow(doctorId);
        List<LocalTime> slots = new ArrayList<>();
        if (!doctor.isActive() || date == null) {
            return slots;
        }
        WorkingHours hours = doctor.getWorkingHoursFor(date.getDayOfWeek());
        if (hours == null) {
            return slots;
        }
        int step = doctor.getSlotDurationMinutes();
        LocalTime cursor = hours.getStartTime();
        while (!cursor.plusMinutes(step).isAfter(hours.getEndTime())) {
            LocalTime slotStart = cursor;
            LocalTime slotEnd = cursor.plusMinutes(step);
            if (!hasOverlappingBooking(doctor.getId(), date, slotStart, slotEnd, null)) {
                slots.add(slotStart);
            }
            cursor = slotEnd;
        }
        return slots;
    }

    public Optional<Appointment> findById(String appointmentId) {
        return appointmentRepository.findById(appointmentId);
    }

    public Appointment getByIdOrThrow(String appointmentId) {
        return appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ValidationException("Appointment not found: " + appointmentId));
    }

    public List<Appointment> findAll() {
        return appointmentRepository.findAll().stream()
                .sorted(Comparator.comparing(Appointment::getDate).thenComparing(Appointment::getStartTime))
                .collect(Collectors.toList());
    }

    public List<Appointment> findByDate(LocalDate date) {
        return appointmentRepository.findBy(a -> date != null && date.equals(a.getDate())).stream()
                .sorted(Comparator.comparing(Appointment::getStartTime))
                .collect(Collectors.toList());
    }

    public List<Appointment> findByDateRange(LocalDate from, LocalDate to) {
        return appointmentRepository.findBy(a -> a.getDate() != null
                && !a.getDate().isBefore(from) && !a.getDate().isAfter(to)).stream()
                .sorted(Comparator.comparing(Appointment::getDate).thenComparing(Appointment::getStartTime))
                .collect(Collectors.toList());
    }

    public List<Appointment> findByDoctorAndDate(String doctorId, LocalDate date) {
        return appointmentRepository.findBy(a -> doctorId.equals(a.getDoctorId()) && date.equals(a.getDate()))
                .stream()
                .sorted(Comparator.comparing(Appointment::getStartTime))
                .collect(Collectors.toList());
    }

    public List<Appointment> findByPatient(String patientId) {
        return appointmentRepository.findBy(a -> patientId != null && patientId.equals(a.getPatientId()))
                .stream()
                .sorted(Comparator.comparing(Appointment::getDate).reversed())
                .collect(Collectors.toList());
    }

    private void validateDoctorAvailability(Doctor doctor, LocalDate date,
                                            LocalTime startTime, LocalTime endTime,
                                            String excludeAppointmentId) {
        if (!doctor.isSlotWithinWorkingHours(date.getDayOfWeek(), startTime, endTime)) {
            WorkingHours wh = doctor.getWorkingHoursFor(date.getDayOfWeek());
            String detail = wh == null
                    ? doctor.getFullName() + " does not work on " + date.getDayOfWeek()
                    : "Working hours on " + date.getDayOfWeek() + " are " + wh;
            throw new ValidationException("Requested time slot (" + startTime + " - " + endTime
                    + ") is outside doctor's working hours. " + detail + ".");
        }
        if (hasOverlappingBooking(doctor.getId(), date, startTime, endTime, excludeAppointmentId)) {
            throw new ValidationException("Double-booking conflict: " + doctor.getFullName()
                    + " already has an appointment overlapping " + startTime + " - " + endTime + " on " + date + ".");
        }
    }

    private boolean hasOverlappingBooking(String doctorId, LocalDate date,
                                          LocalTime startTime, LocalTime endTime,
                                          String excludeAppointmentId) {
        return !appointmentRepository.findBy(a ->
                doctorId.equals(a.getDoctorId())
                        && (excludeAppointmentId == null || !excludeAppointmentId.equals(a.getId()))
                        && a.getStatus() != AppointmentStatus.CANCELLED
                        && a.getStatus() != AppointmentStatus.NO_SHOW
                        && a.overlapsWith(date, startTime, endTime)
        ).isEmpty();
    }

    private void publishStatusChange(Appointment saved, String verb) {
        eventBus.publish(new HospitalEvent(
                HospitalEvent.Type.APPOINTMENT_UPDATED,
                "Appointments",
                verb + " appointment " + saved.getId() + " (" + saved.getStatus().getDisplayName() + ")",
                saved.getId(),
                session.getCurrentActorName()
        ));
    }
}
