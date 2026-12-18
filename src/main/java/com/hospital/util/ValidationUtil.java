package com.hospital.util;

import com.hospital.exception.ValidationException;

import java.time.LocalDate;
import java.util.regex.Pattern;

/**
 * Centralized validation helpers enforcing SRP across domain services.
 */
public final class ValidationUtil {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[+]?[0-9\\s-]{8,16}$");
    private static final Pattern NATIONAL_ID_PATTERN =
            Pattern.compile("^[0-9]{10,16}$");

    private ValidationUtil() {
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException(fieldName + " is required and cannot be blank.");
        }
        return value.trim();
    }

    public static <T> T requireNonNull(T value, String fieldName) {
        if (value == null) {
            throw new ValidationException(fieldName + " is required.");
        }
        return value;
    }

    public static String requireValidPhone(String phone) {
        String cleaned = requireNonBlank(phone, "Phone number");
        if (!PHONE_PATTERN.matcher(cleaned).matches()) {
            throw new ValidationException("Invalid phone number format: " + phone);
        }
        return cleaned;
    }

    public static String validateOptionalEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return "";
        }
        String cleaned = email.trim();
        if (!EMAIL_PATTERN.matcher(cleaned).matches()) {
            throw new ValidationException("Invalid email format: " + email);
        }
        return cleaned;
    }

    public static String requireValidNationalId(String nationalId) {
        String cleaned = requireNonBlank(nationalId, "National ID");
        if (!NATIONAL_ID_PATTERN.matcher(cleaned).matches()) {
            throw new ValidationException("National ID must be 10 to 16 digits.");
        }
        return cleaned;
    }

    public static void requirePositive(double value, String fieldName) {
        if (Double.isNaN(value) || Double.isInfinite(value) || value <= 0.0) {
            throw new ValidationException(fieldName + " must be greater than zero.");
        }
    }

    public static void requireNonNegative(double value, String fieldName) {
        if (Double.isNaN(value) || Double.isInfinite(value) || value < 0.0) {
            throw new ValidationException(fieldName + " cannot be negative.");
        }
    }

    public static void requirePositiveInt(int value, String fieldName) {
        if (value <= 0) {
            throw new ValidationException(fieldName + " must be a positive integer.");
        }
    }

    public static void requirePastOrPresentDate(LocalDate date, String fieldName) {
        requireNonNull(date, fieldName);
        if (date.isAfter(LocalDate.now())) {
            throw new ValidationException(fieldName + " cannot be in the future.");
        }
    }
}
