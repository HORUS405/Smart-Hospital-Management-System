package com.hospital.queue;

/**
 * Status of a patient token in the live waiting queue.
 */
public enum QueueStatus {
    WAITING("Waiting"),
    CALLED("Called"),
    IN_CONSULTATION("In Consultation"),
    COMPLETED("Completed"),
    NO_SHOW("No Show"),
    SKIPPED("Skipped");

    private final String displayName;

    QueueStatus(String displayName) {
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
