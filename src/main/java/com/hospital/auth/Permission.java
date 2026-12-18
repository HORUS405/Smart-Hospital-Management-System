package com.hospital.auth;

/**
 * Granular permissions enforced by the RBAC Protection Proxy pattern.
 */
public enum Permission {
    VIEW_DASHBOARD,
    MANAGE_USERS,
    VIEW_PATIENTS,
    MANAGE_PATIENTS,
    VIEW_DOCTORS,
    MANAGE_DOCTORS,
    MANAGE_DEPARTMENTS,
    VIEW_APPOINTMENTS,
    MANAGE_APPOINTMENTS,
    MANAGE_QUEUE,
    CONDUCT_CONSULTATION,
    VIEW_PHARMACY,
    DISPENSE_MEDICATION,
    MANAGE_INVENTORY,
    VIEW_BILLING,
    MANAGE_BILLING,
    VIEW_REPORTS
}
