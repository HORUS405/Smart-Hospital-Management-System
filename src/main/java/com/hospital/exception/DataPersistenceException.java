package com.hospital.exception;

/**
 * Thrown when file-based persistence encounters I/O errors, corruption, or write failures.
 */
public class DataPersistenceException extends HospitalException {
    public DataPersistenceException(String message) {
        super("DATA_PERSISTENCE_ERROR", message);
    }

    public DataPersistenceException(String message, Throwable cause) {
        super("DATA_PERSISTENCE_ERROR", message, cause);
    }
}
