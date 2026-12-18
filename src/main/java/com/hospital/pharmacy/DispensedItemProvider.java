package com.hospital.pharmacy;

import java.util.List;

/**
 * Focused read-only interface (Interface Segregation Principle - ISP) exposing
 * dispensed medication items and low-stock alerts to Billing and Dashboard modules.
 */
public interface DispensedItemProvider {
    List<DispenseRecord> findDispensedByAppointment(String appointmentId);

    List<Medication> findLowStockMedications();

    List<Medication> findOutOfStockMedications();
}
