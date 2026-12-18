package com.hospital.exception;

/**
 * Thrown by the RBAC Protection Proxy when an authenticated user lacks permission for an operation.
 */
public class UnauthorizedActionException extends HospitalException {
    public UnauthorizedActionException(String message) {
        super("UNAUTHORIZED_ACTION", message);
    }
}
