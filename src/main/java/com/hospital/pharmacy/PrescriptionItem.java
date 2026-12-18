package com.hospital.pharmacy;

/**
 * Single medication line item inside a doctor's {@link Prescription}.
 */
public class PrescriptionItem {
    private String medicationId;
    private String medicationName;
    private String dosage;
    private String frequency;
    private int durationDays;
    private int prescribedQuantity;
    private int dispensedQuantity;
    private double unitPrice;

    public PrescriptionItem() {
    }

    public PrescriptionItem(String medicationId, String medicationName, String dosage,
                            String frequency, int durationDays, int prescribedQuantity,
                            double unitPrice) {
        this.medicationId = medicationId;
        this.medicationName = medicationName;
        this.dosage = dosage;
        this.frequency = frequency;
        this.durationDays = durationDays;
        this.prescribedQuantity = prescribedQuantity;
        this.dispensedQuantity = 0;
        this.unitPrice = unitPrice;
    }

    public int getRemainingQuantity() {
        return Math.max(0, prescribedQuantity - dispensedQuantity);
    }

    public boolean isFullyDispensed() {
        return dispensedQuantity >= prescribedQuantity;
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

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }

    public String getFrequency() {
        return frequency;
    }

    public void setFrequency(String frequency) {
        this.frequency = frequency;
    }

    public int getDurationDays() {
        return durationDays;
    }

    public void setDurationDays(int durationDays) {
        this.durationDays = durationDays;
    }

    public int getPrescribedQuantity() {
        return prescribedQuantity;
    }

    public void setPrescribedQuantity(int prescribedQuantity) {
        this.prescribedQuantity = prescribedQuantity;
    }

    public int getDispensedQuantity() {
        return dispensedQuantity;
    }

    public void setDispensedQuantity(int dispensedQuantity) {
        this.dispensedQuantity = dispensedQuantity;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
    }
}
