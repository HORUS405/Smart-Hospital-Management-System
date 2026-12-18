package com.hospital.patient;

import com.hospital.auth.Permission;
import com.hospital.auth.PermissionChecker;
import com.hospital.auth.UserSession;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Proxy Pattern (Structural, Bonus):
 * Protection Proxy wrapping {@link PatientService} to enforce role-based access control
 * before executing restricted patient management operations.
 */
public class SecuredPatientServiceProxy implements PatientService {
    private final PatientService delegate;
    private final UserSession session;

    public SecuredPatientServiceProxy(PatientService delegate, UserSession session) {
        this.delegate = delegate;
        this.session = session;
    }

    @Override
    public Patient registerPatient(String fullName, String nationalId, LocalDate dateOfBirth,
                                   String gender, String phone, String email, String address,
                                   String bloodType, String allergies, String emergencyContact) {
        PermissionChecker.requirePermission(session, Permission.MANAGE_PATIENTS, "register a new patient");
        return delegate.registerPatient(fullName, nationalId, dateOfBirth, gender, phone,
                email, address, bloodType, allergies, emergencyContact);
    }

    @Override
    public Patient updatePatient(String patientId, String fullName, String nationalId, LocalDate dateOfBirth,
                                 String gender, String phone, String email, String address,
                                 String bloodType, String allergies, String emergencyContact) {
        PermissionChecker.requirePermission(session, Permission.MANAGE_PATIENTS, "update patient information");
        return delegate.updatePatient(patientId, fullName, nationalId, dateOfBirth, gender, phone,
                email, address, bloodType, allergies, emergencyContact);
    }

    @Override
    public Optional<Patient> findById(String patientId) {
        PermissionChecker.requirePermission(session, Permission.VIEW_PATIENTS, "view patient records");
        return delegate.findById(patientId);
    }

    @Override
    public Patient getByIdOrThrow(String patientId) {
        PermissionChecker.requirePermission(session, Permission.VIEW_PATIENTS, "view patient records");
        return delegate.getByIdOrThrow(patientId);
    }

    @Override
    public List<Patient> findAll() {
        PermissionChecker.requirePermission(session, Permission.VIEW_PATIENTS, "view patient directory");
        return delegate.findAll();
    }

    @Override
    public List<Patient> search(String query, String bloodTypeFilter) {
        PermissionChecker.requirePermission(session, Permission.VIEW_PATIENTS, "search patients");
        return delegate.search(query, bloodTypeFilter);
    }
}
