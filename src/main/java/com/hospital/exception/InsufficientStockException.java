package com.hospital.exception;

/**
 * Thrown when pharmacy dispensing requests exceed available medication inventory.
 */
public class InsufficientStockException extends HospitalException {
    public InsufficientStockException(String message) {
        super("INSUFFICIENT_STOCK", message);
    }
}
