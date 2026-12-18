package com.hospital.auth;

/**
 * The five system roles defined in the Smart Hospital Management System specification.
 */
public enum Role {
    ADMIN("Administrator"),
    RECEPTIONIST("Receptionist"),
    DOCTOR("Doctor"),
    PHARMACIST("Pharmacist"),
    ACCOUNTANT("Accountant");

    private final String displayName;

    Role(String displayName) {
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
