package com.hospital.doctor;

import java.time.LocalTime;

/**
 * Represents a doctor's daily working hours interval.
 */
public class WorkingHours {
    private LocalTime startTime;
    private LocalTime endTime;

    public WorkingHours() {
    }

    public WorkingHours(LocalTime startTime, LocalTime endTime) {
        this.startTime = startTime;
        this.endTime = endTime;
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

    public boolean containsSlot(LocalTime slotStart, LocalTime slotEnd) {
        if (startTime == null || endTime == null || slotStart == null || slotEnd == null) {
            return false;
        }
        return !slotStart.isBefore(startTime) && !slotEnd.isAfter(endTime) && slotStart.isBefore(slotEnd);
    }

    @Override
    public String toString() {
        return startTime + " - " + endTime;
    }
}
