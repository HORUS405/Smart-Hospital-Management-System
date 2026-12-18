package com.hospital.util;

import java.time.LocalDateTime;

/**
 * Immutable event payload for the hospital Observer event bus and Dashboard recent activity feed.
 */
public class HospitalEvent {
    public enum Type {
        PATIENT_REGISTERED,
        PATIENT_UPDATED,
        DOCTOR_UPDATED,
        APPOINTMENT_BOOKED,
        APPOINTMENT_UPDATED,
        APPOINTMENT_CANCELLED,
        QUEUE_UPDATED,
        CONSULTATION_COMPLETED,
        PRESCRIPTION_ISSUED,
        MEDICATION_DISPENSED,
        LOW_STOCK_ALERT,
        INVOICE_CREATED,
        PAYMENT_RECORDED
    }

    private final Type type;
    private final String category;
    private final String message;
    private final String referenceId;
    private final String actor;
    private final LocalDateTime timestamp;

    public HospitalEvent(Type type, String category, String message, String referenceId, String actor) {
        this.type = type;
        this.category = category;
        this.message = message;
        this.referenceId = referenceId;
        this.actor = actor == null ? "System" : actor;
        this.timestamp = LocalDateTime.now();
    }

    public Type getType() {
        return type;
    }

    public String getCategory() {
        return category;
    }

    public String getMessage() {
        return message;
    }

    public String getReferenceId() {
        return referenceId;
    }

    public String getActor() {
        return actor;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}
