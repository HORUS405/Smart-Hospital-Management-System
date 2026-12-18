package com.hospital.auth;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Abstract Product in the Factory Method pattern representing an authenticated hospital user.
 * Concrete role subclasses encapsulate role-specific permissions and landing screens.
 */
public abstract class User {
    private final String id;
    private final String username;
    private final String fullName;
    private final Role role;
    private final String linkedDoctorId;
    private final Set<Permission> permissions;

    protected User(String id, String username, String fullName, Role role,
                   String linkedDoctorId, Set<Permission> permissions) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.linkedDoctorId = linkedDoctorId;
        this.permissions = Collections.unmodifiableSet(EnumSet.copyOf(permissions));
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public Role getRole() {
        return role;
    }

    public String getLinkedDoctorId() {
        return linkedDoctorId;
    }

    public Set<Permission> getPermissions() {
        return permissions;
    }

    public boolean hasPermission(Permission permission) {
        return permissions.contains(permission);
    }

    public abstract String getDefaultScreenKey();

    public static final class AdminUser extends User {
        public AdminUser(UserAccount acc) {
            super(acc.getId(), acc.getUsername(), acc.getFullName(), Role.ADMIN,
                    acc.getLinkedDoctorId(), EnumSet.allOf(Permission.class));
        }

        @Override
        public String getDefaultScreenKey() {
            return "DASHBOARD";
        }
    }

    public static final class ReceptionistUser extends User {
        public ReceptionistUser(UserAccount acc) {
            super(acc.getId(), acc.getUsername(), acc.getFullName(), Role.RECEPTIONIST,
                    acc.getLinkedDoctorId(), EnumSet.of(
                            Permission.VIEW_DASHBOARD,
                            Permission.VIEW_PATIENTS,
                            Permission.MANAGE_PATIENTS,
                            Permission.VIEW_DOCTORS,
                            Permission.VIEW_APPOINTMENTS,
                            Permission.MANAGE_APPOINTMENTS,
                            Permission.MANAGE_QUEUE,
                            Permission.VIEW_BILLING
                    ));
        }

        @Override
        public String getDefaultScreenKey() {
            return "APPOINTMENTS";
        }
    }

    public static final class DoctorUser extends User {
        public DoctorUser(UserAccount acc) {
            super(acc.getId(), acc.getUsername(), acc.getFullName(), Role.DOCTOR,
                    acc.getLinkedDoctorId(), EnumSet.of(
                            Permission.VIEW_DASHBOARD,
                            Permission.VIEW_PATIENTS,
                            Permission.VIEW_DOCTORS,
                            Permission.VIEW_APPOINTMENTS,
                            Permission.MANAGE_QUEUE,
                            Permission.CONDUCT_CONSULTATION,
                            Permission.VIEW_PHARMACY
                    ));
        }

        @Override
        public String getDefaultScreenKey() {
            return "CONSULTATION";
        }
    }

    public static final class PharmacistUser extends User {
        public PharmacistUser(UserAccount acc) {
            super(acc.getId(), acc.getUsername(), acc.getFullName(), Role.PHARMACIST,
                    acc.getLinkedDoctorId(), EnumSet.of(
                            Permission.VIEW_DASHBOARD,
                            Permission.VIEW_PATIENTS,
                            Permission.VIEW_PHARMACY,
                            Permission.DISPENSE_MEDICATION,
                            Permission.MANAGE_INVENTORY
                    ));
        }

        @Override
        public String getDefaultScreenKey() {
            return "PHARMACY";
        }
    }

    public static final class AccountantUser extends User {
        public AccountantUser(UserAccount acc) {
            super(acc.getId(), acc.getUsername(), acc.getFullName(), Role.ACCOUNTANT,
                    acc.getLinkedDoctorId(), EnumSet.of(
                            Permission.VIEW_DASHBOARD,
                            Permission.VIEW_PATIENTS,
                            Permission.VIEW_BILLING,
                            Permission.MANAGE_BILLING,
                            Permission.VIEW_REPORTS
                    ));
        }

        @Override
        public String getDefaultScreenKey() {
            return "BILLING";
        }
    }
}
