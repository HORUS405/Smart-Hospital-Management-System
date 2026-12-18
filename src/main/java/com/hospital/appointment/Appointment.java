package com.hospital.appointment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Domain model for a scheduled hospital appointment.
 * Delegates lifecycle transition validation to {@link AppointmentState} (State Pattern).
 */
public class Appointment {
    private String id;
    private String patientId;
    private String doctorId;
    private String departmentId;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private String reason;
    private AppointmentStatus status;
    private String notes;
    private LocalDateTime createdAt;

    public Appointment() {
    }

    public Appointment(String id, String patientId, String doctorId, String departmentId,
                       LocalDate date, LocalTime startTime, LocalTime endTime,
                       String reason, AppointmentStatus status, String notes, LocalDateTime createdAt) {
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.departmentId = departmentId;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.reason = reason;
        this.status = status;
        this.notes = notes;
        this.createdAt = createdAt;
    }

    public AppointmentState resolveState() {
        return AppointmentState.fromStatus(this.status);
    }

    public void checkIn() {
        resolveState().checkIn(this);
    }

    public void startConsultation() {
        resolveState().startConsultation(this);
    }

    public void complete() {
        resolveState().complete(this);
    }

    public void cancel() {
        resolveState().cancel(this);
    }

    public void markNoShow() {
        resolveState().markNoShow(this);
    }

    public boolean overlapsWith(LocalDate otherDate, LocalTime otherStart, LocalTime otherEnd) {
        if (this.date == null || !this.date.equals(otherDate)) {
            return false;
        }
        return this.startTime.isBefore(otherEnd) && otherStart.isBefore(this.endTime);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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

    public String getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(String departmentId) {
        this.departmentId = departmentId;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public void setStatus(AppointmentStatus status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
