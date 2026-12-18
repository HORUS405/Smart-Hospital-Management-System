package com.hospital.consultation;

/**
 * Represents a diagnostic/laboratory test requested during a consultation.
 */
public class LabTestRequest {
    private String testName;
    private double fee;
    private String instructions;

    public LabTestRequest() {
    }

    public LabTestRequest(String testName, double fee, String instructions) {
        this.testName = testName;
        this.fee = fee;
        this.instructions = instructions;
    }

    public String getTestName() {
        return testName;
    }

    public void setTestName(String testName) {
        this.testName = testName;
    }

    public double getFee() {
        return fee;
    }

    public void setFee(double fee) {
        this.fee = fee;
    }

    public String getInstructions() {
        return instructions;
    }

    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }

    @Override
    public String toString() {
        return testName + " (" + String.format("%.2f", fee) + " EGP)";
    }
}
