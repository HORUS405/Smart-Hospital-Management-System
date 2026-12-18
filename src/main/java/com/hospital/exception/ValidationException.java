package com.hospital.exception;

/**
 * Thrown when input data violates business rules, format constraints, or uniqueness requirements.
 */
public class ValidationException extends HospitalException {
    public ValidationException(String message) {
        super("VALIDATION_ERROR", message);
    }
}
