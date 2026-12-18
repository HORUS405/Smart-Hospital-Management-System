package com.hospital.exception;

/**
 * Base runtime exception for all domain and system errors in the Smart Hospital Management System.
 */
public class HospitalException extends RuntimeException {
    private final String errorCode;

    public HospitalException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public HospitalException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
