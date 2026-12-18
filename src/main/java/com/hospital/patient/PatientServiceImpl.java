package com.hospital.patient;

import com.hospital.auth.UserSession;
import com.hospital.core.HospitalEventBus;
import com.hospital.exception.ValidationException;
import com.hospital.persistence.Repository;
import com.hospital.util.HospitalEvent;
import com.hospital.util.IdGenerator;
import com.hospital.util.ValidationUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Core Patient Management business logic (SRP, DIP).
 * Enforces unique ID generation, input validation, duplicate prevention, and multi-criteria search.
 */
public class PatientServiceImpl implements PatientService {
    private final Repository<Patient, String> patientRepository;
    private final HospitalEventBus eventBus;
    private final UserSession session;

    public PatientServiceImpl(Repository<Patient, String> patientRepository,
                              HospitalEventBus eventBus,
                              UserSession session) {
        this.patientRepository = patientRepository;
        this.eventBus = eventBus;
        this.session = session;
    }

    @Override
    public Patient registerPatient(String fullName, String nationalId, LocalDate dateOfBirth,
                                   String gender, String phone, String email, String address,
                                   String bloodType, String allergies, String emergencyContact) {
        String cleanName = ValidationUtil.requireNonBlank(fullName, "Patient full name");
        String cleanNationalId = ValidationUtil.requireValidNationalId(nationalId);
        ValidationUtil.requirePastOrPresentDate(dateOfBirth, "Date of birth");
        String cleanGender = ValidationUtil.requireNonBlank(gender, "Gender");
        String cleanPhone = ValidationUtil.requireValidPhone(phone);
        String cleanEmail = ValidationUtil.validateOptionalEmail(email);
        String cleanAddress = address == null ? "" : address.trim();
        String cleanBlood = (bloodType == null || bloodType.trim().isEmpty()) ? "Unknown" : bloodType.trim();
        String cleanAllergies = (allergies == null || allergies.trim().isEmpty()) ? "None" : allergies.trim();
        String cleanEmergency = emergencyContact == null ? "" : emergencyContact.trim();

        checkDuplicate(cleanNationalId, cleanPhone, null);

        List<String> existingIds = patientRepository.findAll().stream()
                .map(Patient::getId)
                .collect(Collectors.toList());
        String newId = IdGenerator.nextId("PAT", existingIds);

        Patient patient = new Patient(
                newId, cleanName, cleanNationalId, dateOfBirth, cleanGender,
                cleanPhone, cleanEmail, cleanAddress, cleanBlood, cleanAllergies,
                cleanEmergency, LocalDateTime.now()
        );
        Patient saved = patientRepository.save(patient);
        eventBus.publish(new HospitalEvent(
                HospitalEvent.Type.PATIENT_REGISTERED,
                "Patients",
                "Registered new patient " + saved.getFullName() + " (" + saved.getId() + ")",
                saved.getId(),
                session.getCurrentActorName()
        ));
        return saved;
    }

    @Override
    public Patient updatePatient(String patientId, String fullName, String nationalId, LocalDate dateOfBirth,
                                 String gender, String phone, String email, String address,
                                 String bloodType, String allergies, String emergencyContact) {
        Patient existing = getByIdOrThrow(patientId);

        String cleanName = ValidationUtil.requireNonBlank(fullName, "Patient full name");
        String cleanNationalId = ValidationUtil.requireValidNationalId(nationalId);
        ValidationUtil.requirePastOrPresentDate(dateOfBirth, "Date of birth");
        String cleanGender = ValidationUtil.requireNonBlank(gender, "Gender");
        String cleanPhone = ValidationUtil.requireValidPhone(phone);
        String cleanEmail = ValidationUtil.validateOptionalEmail(email);

        checkDuplicate(cleanNationalId, cleanPhone, patientId);

        existing.setFullName(cleanName);
        existing.setNationalId(cleanNationalId);
        existing.setDateOfBirth(dateOfBirth);
        existing.setGender(cleanGender);
        existing.setPhone(cleanPhone);
        existing.setEmail(cleanEmail);
        existing.setAddress(address == null ? "" : address.trim());
        existing.setBloodType((bloodType == null || bloodType.trim().isEmpty()) ? "Unknown" : bloodType.trim());
        existing.setAllergies((allergies == null || allergies.trim().isEmpty()) ? "None" : allergies.trim());
        existing.setEmergencyContact(emergencyContact == null ? "" : emergencyContact.trim());

        Patient saved = patientRepository.save(existing);
        eventBus.publish(new HospitalEvent(
                HospitalEvent.Type.PATIENT_UPDATED,
                "Patients",
                "Updated patient record for " + saved.getFullName() + " (" + saved.getId() + ")",
                saved.getId(),
                session.getCurrentActorName()
        ));
        return saved;
    }

    @Override
    public Optional<Patient> findById(String patientId) {
        if (patientId == null || patientId.isBlank()) {
            return Optional.empty();
        }
        return patientRepository.findById(patientId.trim());
    }

    @Override
    public Patient getByIdOrThrow(String patientId) {
        return findById(patientId)
                .orElseThrow(() -> new ValidationException("Patient not found with ID: " + patientId));
    }

    @Override
    public List<Patient> findAll() {
        return patientRepository.findAll();
    }

    @Override
    public List<Patient> search(String query, String bloodTypeFilter) {
        String q = query == null ? "" : query.trim().toLowerCase();
        String blood = bloodTypeFilter == null ? "" : bloodTypeFilter.trim();

        return patientRepository.findBy(p -> {
            boolean matchesBlood = blood.isEmpty() || blood.equalsIgnoreCase("All")
                    || (p.getBloodType() != null && p.getBloodType().equalsIgnoreCase(blood));
            if (!matchesBlood) {
                return false;
            }
            if (q.isEmpty()) {
                return true;
            }
            return contains(p.getId(), q)
                    || contains(p.getFullName(), q)
                    || contains(p.getNationalId(), q)
                    || contains(p.getPhone(), q)
                    || contains(p.getEmail(), q);
        });
    }

    private void checkDuplicate(String nationalId, String phone, String excludePatientId) {
        for (Patient p : patientRepository.findAll()) {
            if (excludePatientId != null && excludePatientId.equals(p.getId())) {
                continue;
            }
            if (nationalId.equals(p.getNationalId())) {
                throw new ValidationException("A patient with National ID '" + nationalId + "' already exists (" + p.getId() + ").");
            }
            if (normalizePhone(phone).equals(normalizePhone(p.getPhone()))) {
                throw new ValidationException("A patient with phone number '" + phone + "' already exists (" + p.getId() + ").");
            }
        }
    }

    private String normalizePhone(String phone) {
        return phone == null ? "" : phone.replaceAll("[\\s-]", "");
    }

    private boolean contains(String field, String queryLower) {
        return field != null && field.toLowerCase().contains(queryLower);
    }
}
