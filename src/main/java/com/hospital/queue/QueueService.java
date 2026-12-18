package com.hospital.queue;

import com.hospital.appointment.Appointment;
import com.hospital.appointment.AppointmentService;
import com.hospital.auth.UserSession;
import com.hospital.core.HospitalEventBus;
import com.hospital.exception.InvalidStateTransitionException;
import com.hospital.exception.ValidationException;
import com.hospital.persistence.Repository;
import com.hospital.util.HospitalEvent;
import com.hospital.util.IdGenerator;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Patient Check-In & Live Queue Management Service (Member 2).
 * Handles token generation, priority ordering, calling next patients,
 * non-responding patient escalation, and Observer notifications.
 */
public class QueueService {
    public static final int MAX_CALL_ATTEMPTS = 3;

    private final Repository<QueueToken, String> queueRepository;
    private final AppointmentService appointmentService;
    private final HospitalEventBus eventBus;
    private final UserSession session;

    public QueueService(Repository<QueueToken, String> queueRepository,
                        AppointmentService appointmentService,
                        HospitalEventBus eventBus,
                        UserSession session) {
        this.queueRepository = queueRepository;
        this.appointmentService = appointmentService;
        this.eventBus = eventBus;
        this.session = session;
    }

    public QueueToken checkInPatient(String appointmentId, QueuePriority priority) {
        QueuePriority effectivePriority = priority == null ? QueuePriority.NORMAL : priority;
        Appointment appointment = appointmentService.checkInAppointment(appointmentId);

        boolean alreadyQueued = !queueRepository.findBy(
                t -> appointmentId.equals(t.getAppointmentId())
                        && t.getStatus() != QueueStatus.COMPLETED
                        && t.getStatus() != QueueStatus.NO_SHOW
        ).isEmpty();
        if (alreadyQueued) {
            throw new ValidationException("Patient is already checked into the live queue for appointment " + appointmentId);
        }

        List<String> existingIds = queueRepository.findAll().stream()
                .map(QueueToken::getId)
                .collect(Collectors.toList());
        String id = IdGenerator.nextId("TOK", existingIds);

        LocalDate today = appointment.getDate() != null ? appointment.getDate() : LocalDate.now();
        long countForDay = queueRepository.findBy(t -> today.equals(t.getQueueDate())).size();
        String tokenNumber = String.format("%s-%03d", effectivePriority.getTokenPrefix(), countForDay + 1);

        QueueToken token = new QueueToken(
                id, tokenNumber, appointment.getId(), appointment.getPatientId(),
                appointment.getDoctorId(), effectivePriority, QueueStatus.WAITING,
                today, LocalDateTime.now()
        );
        QueueToken saved = queueRepository.save(token);
        publishQueueEvent("Checked in token " + saved.getTokenNumber()
                + " (" + effectivePriority.getDisplayName() + ")", saved.getId());
        return saved;
    }

    public QueueToken callNextPatient(String doctorIdFilter) {
        List<QueueToken> waiting = getOrderedActiveQueue(doctorIdFilter).stream()
                .filter(t -> t.getStatus() == QueueStatus.WAITING)
                .collect(Collectors.toList());
        if (waiting.isEmpty()) {
            throw new ValidationException("No waiting patients in the queue"
                    + (doctorIdFilter != null && !doctorIdFilter.isBlank() ? " for the selected doctor." : "."));
        }
        QueueToken next = waiting.get(0);
        next.setStatus(QueueStatus.CALLED);
        next.setCalledTime(LocalDateTime.now());
        next.setCallAttempts(next.getCallAttempts() + 1);
        QueueToken saved = queueRepository.save(next);
        publishQueueEvent("Called patient token " + saved.getTokenNumber()
                + " (Attempt #" + saved.getCallAttempts() + ")", saved.getId());
        return saved;
    }

    public QueueToken startConsultation(String tokenId) {
        QueueToken token = getByIdOrThrow(tokenId);
        if (token.getStatus() != QueueStatus.CALLED && token.getStatus() != QueueStatus.WAITING) {
            throw new InvalidStateTransitionException(
                    "Cannot start consultation for token in status: " + token.getStatus().getDisplayName());
        }
        appointmentService.startConsultation(token.getAppointmentId());
        token.setStatus(QueueStatus.IN_CONSULTATION);
        if (token.getCalledTime() == null) {
            token.setCalledTime(LocalDateTime.now());
        }
        QueueToken saved = queueRepository.save(token);
        publishQueueEvent("Token " + saved.getTokenNumber() + " entered consultation", saved.getId());
        return saved;
    }

    /**
     * Handles a non-responding called patient: recalls them up to {@link #MAX_CALL_ATTEMPTS};
     * if max attempts exceeded or forceNoShow is true, marks both token and appointment as NO_SHOW.
     */
    public QueueToken handleNonRespondingPatient(String tokenId, boolean markAsNoShowNow) {
        QueueToken token = getByIdOrThrow(tokenId);
        if (token.getStatus() != QueueStatus.CALLED) {
            throw new InvalidStateTransitionException(
                    "Only CALLED patients can be marked non-responding. Current status: " + token.getStatus());
        }
        if (markAsNoShowNow || token.getCallAttempts() >= MAX_CALL_ATTEMPTS) {
            token.setStatus(QueueStatus.NO_SHOW);
            appointmentService.markNoShow(token.getAppointmentId());
            QueueToken saved = queueRepository.save(token);
            publishQueueEvent("Token " + saved.getTokenNumber() + " marked NO SHOW after "
                    + saved.getCallAttempts() + " call(s)", saved.getId());
            return saved;
        } else {
            token.setCallAttempts(token.getCallAttempts() + 1);
            token.setCalledTime(LocalDateTime.now());
            QueueToken saved = queueRepository.save(token);
            publishQueueEvent("Recalled non-responding token " + saved.getTokenNumber()
                    + " (Attempt #" + saved.getCallAttempts() + "/" + MAX_CALL_ATTEMPTS + ")", saved.getId());
            return saved;
        }
    }

    public QueueToken returnToWaiting(String tokenId) {
        QueueToken token = getByIdOrThrow(tokenId);
        if (token.getStatus() != QueueStatus.CALLED) {
            throw new InvalidStateTransitionException("Only CALLED tokens can be returned to WAITING.");
        }
        token.setStatus(QueueStatus.WAITING);
        QueueToken saved = queueRepository.save(token);
        publishQueueEvent("Returned token " + saved.getTokenNumber() + " to waiting queue", saved.getId());
        return saved;
    }

    public Optional<QueueToken> completeByAppointmentId(String appointmentId) {
        Optional<QueueToken> match = queueRepository.findBy(
                t -> appointmentId.equals(t.getAppointmentId())
                        && t.getStatus() != QueueStatus.COMPLETED
                        && t.getStatus() != QueueStatus.NO_SHOW
        ).stream().findFirst();
        if (match.isPresent()) {
            QueueToken token = match.get();
            token.setStatus(QueueStatus.COMPLETED);
            QueueToken saved = queueRepository.save(token);
            publishQueueEvent("Completed queue token " + saved.getTokenNumber(), saved.getId());
            return Optional.of(saved);
        }
        return Optional.empty();
    }

    public void restoreStatus(String tokenId, QueueStatus previousStatus) {
        queueRepository.findById(tokenId).ifPresent(token -> {
            token.setStatus(previousStatus);
            queueRepository.save(token);
        });
    }

    public QueueToken getByIdOrThrow(String tokenId) {
        return queueRepository.findById(tokenId)
                .orElseThrow(() -> new ValidationException("Queue token not found: " + tokenId));
    }

    public Optional<QueueToken> findActiveByAppointmentId(String appointmentId) {
        return queueRepository.findBy(
                t -> appointmentId.equals(t.getAppointmentId())
                        && (t.getStatus() == QueueStatus.WAITING
                        || t.getStatus() == QueueStatus.CALLED
                        || t.getStatus() == QueueStatus.IN_CONSULTATION)
        ).stream().findFirst();
    }

    public List<QueueToken> getOrderedActiveQueue(String doctorIdFilter) {
        return queueRepository.findBy(t ->
                        (t.getStatus() == QueueStatus.WAITING
                                || t.getStatus() == QueueStatus.CALLED
                                || t.getStatus() == QueueStatus.IN_CONSULTATION)
                                && (doctorIdFilter == null || doctorIdFilter.isBlank()
                                || doctorIdFilter.equals(t.getDoctorId())))
                .stream()
                .sorted(Comparator
                        .comparingInt((QueueToken t) -> statusOrder(t.getStatus()))
                        .thenComparingInt(t -> t.getPriority().getRank())
                        .thenComparing(QueueToken::getCheckInTime))
                .collect(Collectors.toList());
    }

    public List<QueueToken> findAll() {
        return queueRepository.findAll();
    }

    public long countByStatus(QueueStatus status) {
        return queueRepository.findBy(t -> t.getStatus() == status).size();
    }

    private int statusOrder(QueueStatus status) {
        return switch (status) {
            case IN_CONSULTATION -> 0;
            case CALLED -> 1;
            case WAITING -> 2;
            default -> 3;
        };
    }

    private void publishQueueEvent(String message, String refId) {
        eventBus.publish(new HospitalEvent(
                HospitalEvent.Type.QUEUE_UPDATED,
                "Queue",
                message,
                refId,
                session.getCurrentActorName()
        ));
    }
}
