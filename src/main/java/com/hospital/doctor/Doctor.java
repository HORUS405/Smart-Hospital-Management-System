package com.hospital.doctor;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.Map;

/**
 * Domain model representing a hospital doctor, their department, consultation fee,
 * appointment slot duration, weekly working schedule, and active status.
 */
public class Doctor {
    private String id;
    private String fullName;
    private String departmentId;
    private String specialization;
    private String phone;
    private String email;
    private double consultationFee;
    private int slotDurationMinutes;
    private Map<DayOfWeek, WorkingHours> workingSchedule;
    private boolean active;

    public Doctor() {
        this.workingSchedule = new EnumMap<>(DayOfWeek.class);
    }

    public Doctor(String id, String fullName, String departmentId, String specialization,
                  String phone, String email, double consultationFee, int slotDurationMinutes,
                  Map<DayOfWeek, WorkingHours> workingSchedule, boolean active) {
        this.id = id;
        this.fullName = fullName;
        this.departmentId = departmentId;
        this.specialization = specialization;
        this.phone = phone;
        this.email = email;
        this.consultationFee = consultationFee;
        this.slotDurationMinutes = slotDurationMinutes;
        this.workingSchedule = workingSchedule != null
                ? new EnumMap<>(workingSchedule)
                : new EnumMap<>(DayOfWeek.class);
        this.active = active;
    }

    public boolean worksOn(DayOfWeek day) {
        return workingSchedule != null && workingSchedule.containsKey(day);
    }

    public WorkingHours getWorkingHoursFor(DayOfWeek day) {
        return workingSchedule == null ? null : workingSchedule.get(day);
    }

    public boolean isSlotWithinWorkingHours(DayOfWeek day, LocalTime start, LocalTime end) {
        WorkingHours hours = getWorkingHoursFor(day);
        return hours != null && hours.containsSlot(start, end);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(String departmentId) {
        this.departmentId = departmentId;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public double getConsultationFee() {
        return consultationFee;
    }

    public void setConsultationFee(double consultationFee) {
        this.consultationFee = consultationFee;
    }

    public int getSlotDurationMinutes() {
        return slotDurationMinutes;
    }

    public void setSlotDurationMinutes(int slotDurationMinutes) {
        this.slotDurationMinutes = slotDurationMinutes;
    }

    public Map<DayOfWeek, WorkingHours> getWorkingSchedule() {
        return workingSchedule;
    }

    public void setWorkingSchedule(Map<DayOfWeek, WorkingHours> workingSchedule) {
        this.workingSchedule = workingSchedule != null
                ? new EnumMap<>(workingSchedule)
                : new EnumMap<>(DayOfWeek.class);
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return fullName + " (" + specialization + ")";
    }
}
