package com.hospital.queue;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Represents a checked-in patient's live queue token.
 */
public class QueueToken {
    private String id;
    private String tokenNumber;
    private String appointmentId;
    private String patientId;
    private String doctorId;
    private QueuePriority priority;
    private QueueStatus status;
    private LocalDate queueDate;
    private LocalDateTime checkInTime;
    private LocalDateTime calledTime;
    private int callAttempts;

    public QueueToken() {
    }

    public QueueToken(String id, String tokenNumber, String appointmentId, String patientId,
                      String doctorId, QueuePriority priority, QueueStatus status,
                      LocalDate queueDate, LocalDateTime checkInTime) {
        this.id = id;
        this.tokenNumber = tokenNumber;
        this.appointmentId = appointmentId;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.priority = priority;
        this.status = status;
        this.queueDate = queueDate;
        this.checkInTime = checkInTime;
        this.callAttempts = 0;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTokenNumber() {
        return tokenNumber;
    }

    public void setTokenNumber(String tokenNumber) {
        this.tokenNumber = tokenNumber;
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

    public QueuePriority getPriority() {
        return priority;
    }

    public void setPriority(QueuePriority priority) {
        this.priority = priority;
    }

    public QueueStatus getStatus() {
        return status;
    }

    public void setStatus(QueueStatus status) {
        this.status = status;
    }

    public LocalDate getQueueDate() {
        return queueDate;
    }

    public void setQueueDate(LocalDate queueDate) {
        this.queueDate = queueDate;
    }

    public LocalDateTime getCheckInTime() {
        return checkInTime;
    }

    public void setCheckInTime(LocalDateTime checkInTime) {
        this.checkInTime = checkInTime;
    }

    public LocalDateTime getCalledTime() {
        return calledTime;
    }

    public void setCalledTime(LocalDateTime calledTime) {
        this.calledTime = calledTime;
    }

    public int getCallAttempts() {
        return callAttempts;
    }

    public void setCallAttempts(int callAttempts) {
        this.callAttempts = callAttempts;
    }
}
