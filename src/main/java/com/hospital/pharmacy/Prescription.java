package com.hospital.pharmacy;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Prescription issued during a medical consultation and fulfilled by the pharmacy.
 */
public class Prescription {
    private String id;
    private String consultationId;
    private String appointmentId;
    private String patientId;
    private String doctorId;
    private List<PrescriptionItem> items;
    private PrescriptionStatus status;
    private String pharmacistNotes;
    private LocalDateTime issuedAt;
    private LocalDateTime lastDispensedAt;

    public Prescription() {
        this.items = new ArrayList<>();
    }

    public Prescription(String id, String consultationId, String appointmentId,
                        String patientId, String doctorId, List<PrescriptionItem> items,
                        PrescriptionStatus status, LocalDateTime issuedAt) {
        this.id = id;
        this.consultationId = consultationId;
        this.appointmentId = appointmentId;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.items = items != null ? new ArrayList<>(items) : new ArrayList<>();
        this.status = status;
        this.issuedAt = issuedAt;
    }

    public double getTotalDispensedCost() {
        return items.stream()
                .mapToDouble(i -> i.getDispensedQuantity() * i.getUnitPrice())
                .sum();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getConsultationId() {
        return consultationId;
    }

    public void setConsultationId(String consultationId) {
        this.consultationId = consultationId;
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

    public List<PrescriptionItem> getItems() {
        return items;
    }

    public void setItems(List<PrescriptionItem> items) {
        this.items = items != null ? new ArrayList<>(items) : new ArrayList<>();
    }

    public PrescriptionStatus getStatus() {
        return status;
    }

    public void setStatus(PrescriptionStatus status) {
        this.status = status;
    }

    public String getPharmacistNotes() {
        return pharmacistNotes;
    }

    public void setPharmacistNotes(String pharmacistNotes) {
        this.pharmacistNotes = pharmacistNotes;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    public void setIssuedAt(LocalDateTime issuedAt) {
        this.issuedAt = issuedAt;
    }

    public LocalDateTime getLastDispensedAt() {
        return lastDispensedAt;
    }

    public void setLastDispensedAt(LocalDateTime lastDispensedAt) {
        this.lastDispensedAt = lastDispensedAt;
    }
}
