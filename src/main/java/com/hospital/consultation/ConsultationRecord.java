package com.hospital.consultation;

import com.hospital.util.ValidationUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Domain model representing a completed medical consultation record.
 * <p>
 * Implements the <b>Builder Pattern (Creational, Bonus)</b> via {@link Builder}
 * to cleanly assemble complex consultation records with optional vitals, symptoms,
 * clinical notes, lab tests, prescription links, and follow-up dates.
 */
public class ConsultationRecord {
    private String id;
    private String appointmentId;
    private String patientId;
    private String doctorId;
    private VitalSigns vitalSigns;
    private String symptoms;
    private String diagnosis;
    private String clinicalNotes;
    private List<LabTestRequest> labTests;
    private String prescriptionId;
    private LocalDate followUpDate;
    private LocalDateTime recordedAt;

    public ConsultationRecord() {
        this.labTests = new ArrayList<>();
    }

    private ConsultationRecord(Builder builder) {
        this.id = builder.id;
        this.appointmentId = builder.appointmentId;
        this.patientId = builder.patientId;
        this.doctorId = builder.doctorId;
        this.vitalSigns = builder.vitalSigns;
        this.symptoms = builder.symptoms;
        this.diagnosis = builder.diagnosis;
        this.clinicalNotes = builder.clinicalNotes;
        this.labTests = new ArrayList<>(builder.labTests);
        this.prescriptionId = builder.prescriptionId;
        this.followUpDate = builder.followUpDate;
        this.recordedAt = builder.recordedAt != null ? builder.recordedAt : LocalDateTime.now();
    }

    public static Builder builder(String appointmentId, String patientId, String doctorId, String diagnosis) {
        return new Builder(appointmentId, patientId, doctorId, diagnosis);
    }

    /**
     * Builder Pattern (Creational, Bonus) for constructing validated {@link ConsultationRecord} instances.
     */
    public static final class Builder {
        private String id;
        private final String appointmentId;
        private final String patientId;
        private final String doctorId;
        private final String diagnosis;
        private VitalSigns vitalSigns;
        private String symptoms = "";
        private String clinicalNotes = "";
        private final List<LabTestRequest> labTests = new ArrayList<>();
        private String prescriptionId;
        private LocalDate followUpDate;
        private LocalDateTime recordedAt;

        public Builder(String appointmentId, String patientId, String doctorId, String diagnosis) {
            this.appointmentId = ValidationUtil.requireNonBlank(appointmentId, "Appointment ID");
            this.patientId = ValidationUtil.requireNonBlank(patientId, "Patient ID");
            this.doctorId = ValidationUtil.requireNonBlank(doctorId, "Doctor ID");
            this.diagnosis = ValidationUtil.requireNonBlank(diagnosis, "Diagnosis");
        }

        public Builder id(String id) {
            this.id = id;
            return this;
        }

        public Builder vitalSigns(VitalSigns vitalSigns) {
            this.vitalSigns = vitalSigns;
            return this;
        }

        public Builder symptoms(String symptoms) {
            this.symptoms = symptoms == null ? "" : symptoms.trim();
            return this;
        }

        public Builder clinicalNotes(String clinicalNotes) {
            this.clinicalNotes = clinicalNotes == null ? "" : clinicalNotes.trim();
            return this;
        }

        public Builder addLabTest(LabTestRequest test) {
            if (test != null) {
                this.labTests.add(test);
            }
            return this;
        }

        public Builder labTests(List<LabTestRequest> tests) {
            if (tests != null) {
                this.labTests.addAll(tests);
            }
            return this;
        }

        public Builder prescriptionId(String prescriptionId) {
            this.prescriptionId = prescriptionId;
            return this;
        }

        public Builder followUpDate(LocalDate followUpDate) {
            this.followUpDate = followUpDate;
            return this;
        }

        public Builder recordedAt(LocalDateTime recordedAt) {
            this.recordedAt = recordedAt;
            return this;
        }

        public ConsultationRecord build() {
            return new ConsultationRecord(this);
        }
    }

    public double getTotalLabTestFees() {
        return labTests == null ? 0.0 : labTests.stream().mapToDouble(LabTestRequest::getFee).sum();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(String appointmentId) {
        this.appointmentId = appointmentId;
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(String doctorId) {
        this.doctorId = doctorId;
    }

    public VitalSigns getVitalSigns() {
        return vitalSigns;
    }

    public void setVitalSigns(VitalSigns vitalSigns) {
        this.vitalSigns = vitalSigns;
    }

    public String getSymptoms() {
        return symptoms;
    }

    public void setSymptoms(String symptoms) {
        this.symptoms = symptoms;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public void setDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    public String getClinicalNotes() {
        return clinicalNotes;
    }

    public void setClinicalNotes(String clinicalNotes) {
        this.clinicalNotes = clinicalNotes;
    }

    public List<LabTestRequest> getLabTests() {
        return labTests;
    }

    public void setLabTests(List<LabTestRequest> labTests) {
        this.labTests = labTests != null ? new ArrayList<>(labTests) : new ArrayList<>();
    }

    public String getPrescriptionId() {
        return prescriptionId;
    }

    public void setPrescriptionId(String prescriptionId) {
        this.prescriptionId = prescriptionId;
    }

    public LocalDate getFollowUpDate() {
        return followUpDate;
    }

    public void setFollowUpDate(LocalDate followUpDate) {
        this.followUpDate = followUpDate;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(LocalDateTime recordedAt) {
        this.recordedAt = recordedAt;
    }
}
