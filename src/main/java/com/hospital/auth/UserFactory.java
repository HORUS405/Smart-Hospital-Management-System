package com.hospital.auth;

import com.hospital.exception.ValidationException;

/**
 * Factory Method Pattern (Creational):
 * Defines the abstract factory method {@link #createUser(UserAccount)} and concrete role creators
 * that instantiate the proper {@link User} subclass with role-specific permissions.
 */
public abstract class UserFactory {

    public abstract User createUser(UserAccount account);

    public static UserFactory forRole(Role role) {
        if (role == null) {
            throw new ValidationException("User role is required.");
        }
        return switch (role) {
            case ADMIN -> new AdminUserFactory();
            case RECEPTIONIST -> new ReceptionistUserFactory();
            case DOCTOR -> new DoctorUserFactory();
            case PHARMACIST -> new PharmacistUserFactory();
            case ACCOUNTANT -> new AccountantUserFactory();
        };
    }

    public static User buildUser(UserAccount account) {
        if (account == null) {
            throw new ValidationException("User account cannot be null.");
        }
        return forRole(account.getRole()).createUser(account);
    }

    public static class AdminUserFactory extends UserFactory {
        @Override
        public User createUser(UserAccount account) {
            return new User.AdminUser(account);
        }
    }

    public static class ReceptionistUserFactory extends UserFactory {
        @Override
        public User createUser(UserAccount account) {
            return new User.ReceptionistUser(account);
        }
    }

    public static class DoctorUserFactory extends UserFactory {
        @Override
        public User createUser(UserAccount account) {
            return new User.DoctorUser(account);
        }
    }

    public static class PharmacistUserFactory extends UserFactory {
        @Override
        public User createUser(UserAccount account) {
            return new User.PharmacistUser(account);
        }
    }

    public static class AccountantUserFactory extends UserFactory {
        @Override
        public User createUser(UserAccount account) {
            return new User.AccountantUser(account);
        }
    }
}
