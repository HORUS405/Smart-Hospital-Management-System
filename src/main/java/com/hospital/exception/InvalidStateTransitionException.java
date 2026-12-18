package com.hospital.exception;

/**
 * Thrown by State pattern implementations when an illegal lifecycle transition is attempted.
 */
public class InvalidStateTransitionException extends HospitalException {
    public InvalidStateTransitionException(String message) {
        super("INVALID_STATE_TRANSITION", message);
    }
}
