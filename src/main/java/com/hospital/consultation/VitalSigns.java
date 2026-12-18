package com.hospital.consultation;

/**
 * Value object capturing patient vital signs recorded during a consultation.
 */
public class VitalSigns {
    private String bloodPressure;
    private int heartRateBpm;
    private double temperatureC;
    private int respiratoryRate;
    private int oxygenSaturation;
    private double weightKg;

    public VitalSigns() {
    }

    public VitalSigns(String bloodPressure, int heartRateBpm, double temperatureC,
                      int respiratoryRate, int oxygenSaturation, double weightKg) {
        this.bloodPressure = bloodPressure;
        this.heartRateBpm = heartRateBpm;
        this.temperatureC = temperatureC;
        this.respiratoryRate = respiratoryRate;
        this.oxygenSaturation = oxygenSaturation;
        this.weightKg = weightKg;
    }

    public String getBloodPressure() {
        return bloodPressure;
    }

    public void setBloodPressure(String bloodPressure) {
        this.bloodPressure = bloodPressure;
    }

    public int getHeartRateBpm() {
        return heartRateBpm;
    }

    public void setHeartRateBpm(int heartRateBpm) {
        this.heartRateBpm = heartRateBpm;
    }

    public double getTemperatureC() {
        return temperatureC;
    }

    public void setTemperatureC(double temperatureC) {
        this.temperatureC = temperatureC;
    }

    public int getRespiratoryRate() {
        return respiratoryRate;
    }

    public void setRespiratoryRate(int respiratoryRate) {
        this.respiratoryRate = respiratoryRate;
    }

    public int getOxygenSaturation() {
        return oxygenSaturation;
    }

    public void setOxygenSaturation(int oxygenSaturation) {
        this.oxygenSaturation = oxygenSaturation;
    }

    public double getWeightKg() {
        return weightKg;
    }

    public void setWeightKg(double weightKg) {
        this.weightKg = weightKg;
    }

    @Override
    public String toString() {
        return "BP: " + bloodPressure + ", HR: " + heartRateBpm + " bpm, Temp: "
                + temperatureC + "°C, SpO2: " + oxygenSaturation + "%";
    }
}
