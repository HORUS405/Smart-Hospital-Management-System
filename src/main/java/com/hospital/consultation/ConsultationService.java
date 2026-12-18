package com.hospital.consultation;

import com.hospital.persistence.Repository;
import com.hospital.util.IdGenerator;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Manages storage and retrieval of patient medical consultation records.
 */
public class ConsultationService {
    private final Repository<ConsultationRecord, String> consultationRepository;

    public ConsultationService(Repository<ConsultationRecord, String> consultationRepository) {
        this.consultationRepository = consultationRepository;
    }

    public ConsultationRecord saveRecord(ConsultationRecord record) {
        if (record.getId() == null || record.getId().isBlank()) {
            List<String> ids = consultationRepository.findAll().stream()
                    .map(ConsultationRecord::getId)
                    .collect(Collectors.toList());
            record.setId(IdGenerator.nextId("CON", ids));
        }
        return consultationRepository.save(record);
    }

    public void deleteRecord(String consultationId) {
        consultationRepository.deleteById(consultationId);
    }

    public Optional<ConsultationRecord> findById(String id) {
        return consultationRepository.findById(id);
    }

    public Optional<ConsultationRecord> findByAppointmentId(String appointmentId) {
        return consultationRepository.findBy(c -> appointmentId != null && appointmentId.equals(c.getAppointmentId()))
                .stream().findFirst();
    }

    public List<ConsultationRecord> findByPatientId(String patientId) {
        return consultationRepository.findBy(c -> patientId != null && patientId.equals(c.getPatientId()))
                .stream()
                .sorted(Comparator.comparing(ConsultationRecord::getRecordedAt).reversed())
                .collect(Collectors.toList());
    }

    public List<ConsultationRecord> findAll() {
        return consultationRepository.findAll().stream()
                .sorted(Comparator.comparing(ConsultationRecord::getRecordedAt).reversed())
                .collect(Collectors.toList());
    }
}
