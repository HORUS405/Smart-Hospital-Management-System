package com.hospital.patient;

import java.time.LocalDate;

/**
 * Full Patient Management service contract.
 */
public interface PatientService extends PatientReadOnlyService {
    Patient registerPatient(String fullName, String nationalId, LocalDate dateOfBirth,
                            String gender, String phone, String email, String address,
                            String bloodType, String allergies, String emergencyContact);

    Patient updatePatient(String patientId, String fullName, String nationalId, LocalDate dateOfBirth,
                          String gender, String phone, String email, String address,
                          String bloodType, String allergies, String emergencyContact);
}
