package com.hospital.patient;

import java.util.List;
import java.util.Optional;

/**
 * Focused read-only interface (Interface Segregation Principle - ISP) consumed by
 * Appointment, Queue, Consultation, Billing, and Dashboard modules.
 */
public interface PatientReadOnlyService {
    Optional<Patient> findById(String patientId);

    Patient getByIdOrThrow(String patientId);

    List<Patient> findAll();

    List<Patient> search(String query, String bloodTypeFilter);
}
