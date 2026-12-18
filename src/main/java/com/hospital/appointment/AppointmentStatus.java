package com.hospital.appointment;

/**
 * Strict appointment lifecycle statuses enforced by the State pattern.
 */
public enum AppointmentStatus {
    BOOKED("Booked"),
    CHECKED_IN("Checked In"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    NO_SHOW("No Show");

    private final String displayName;

    AppointmentStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
