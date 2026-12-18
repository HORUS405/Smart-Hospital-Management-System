package com.hospital.pharmacy;

/**
 * Fulfillment lifecycle of a medical prescription.
 */
public enum PrescriptionStatus {
    PENDING("Pending"),
    PARTIALLY_DISPENSED("Partially Dispensed"),
    DISPENSED("Dispensed"),
    REJECTED("Rejected");

    private final String displayName;

    PrescriptionStatus(String displayName) {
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
