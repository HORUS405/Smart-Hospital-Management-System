package com.hospital.pharmacy;

import java.time.LocalDateTime;

/**
 * Audit record created each time a medication quantity is dispensed to a patient.
 */
public class DispenseRecord {
    private String id;
    private String prescriptionId;
    private String appointmentId;
    private String patientId;
    private String medicationId;
    private String medicationName;
    private int quantityDispensed;
    private double unitPrice;
    private String dispensedBy;
    private LocalDateTime dispensedAt;

    public DispenseRecord() {
    }

    public DispenseRecord(String id, String prescriptionId, String appointmentId, String patientId,
                          String medicationId, String medicationName, int quantityDispensed,
                          double unitPrice, String dispensedBy, LocalDateTime dispensedAt) {
        this.id = id;
        this.prescriptionId = prescriptionId;
        this.appointmentId = appointmentId;
        this.patientId = patientId;
        this.medicationId = medicationId;
        this.medicationName = medicationName;
        this.quantityDispensed = quantityDispensed;
        this.unitPrice = unitPrice;
        this.dispensedBy = dispensedBy;
        this.dispensedAt = dispensedAt;
    }

    public double getTotalCost() {
        return quantityDispensed * unitPrice;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPrescriptionId() {
        return prescriptionId;
    }

    public void setPrescriptionId(String prescriptionId) {
        this.prescriptionId = prescriptionId;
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

    public String getMedicationId() {
        return medicationId;
    }

    public void setMedicationId(String medicationId) {
        this.medicationId = medicationId;
    }

    public String getMedicationName() {
        return medicationName;
    }

    public void setMedicationName(String medicationName) {
        this.medicationName = medicationName;
    }

    public int getQuantityDispensed() {
        return quantityDispensed;
    }

    public void setQuantityDispensed(int quantityDispensed) {
        this.quantityDispensed = quantityDispensed;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
    }

    public String getDispensedBy() {
        return dispensedBy;
    }

    public void setDispensedBy(String dispensedBy) {
        this.dispensedBy = dispensedBy;
    }

    public LocalDateTime getDispensedAt() {
        return dispensedAt;
    }

    public void setDispensedAt(LocalDateTime dispensedAt) {
        this.dispensedAt = dispensedAt;
    }
}
