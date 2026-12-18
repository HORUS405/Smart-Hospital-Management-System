package com.hospital.dashboard;

import com.hospital.appointment.Appointment;
import com.hospital.pharmacy.Medication;
import com.hospital.util.HospitalEvent;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Aggregated live KPI and operational metrics displayed on the Overview Dashboard.
 */
public class DashboardMetrics {
    private final int totalPatients;
    private final int patientsToday;
    private final int appointmentsToday;
    private final int waitingQueueCount;
    private final int calledQueueCount;
    private final int inConsultationCount;
    private final int cancellationsCount;
    private final double totalRevenue;
    private final double outstandingBalance;
    private final int lowStockCount;
    private final int activeDoctorsCount;
    private final Map<LocalDate, Integer> weeklyAppointmentCounts;
    private final List<Appointment> todaysSchedule;
    private final List<Medication> lowStockMedications;
    private final List<HospitalEvent> recentActivity;

    public DashboardMetrics(int totalPatients, int patientsToday, int appointmentsToday,
                            int waitingQueueCount, int calledQueueCount, int inConsultationCount,
                            int cancellationsCount, double totalRevenue, double outstandingBalance,
                            int lowStockCount, int activeDoctorsCount,
                            Map<LocalDate, Integer> weeklyAppointmentCounts,
                            List<Appointment> todaysSchedule,
                            List<Medication> lowStockMedications,
                            List<HospitalEvent> recentActivity) {
        this.totalPatients = totalPatients;
        this.patientsToday = patientsToday;
        this.appointmentsToday = appointmentsToday;
        this.waitingQueueCount = waitingQueueCount;
        this.calledQueueCount = calledQueueCount;
        this.inConsultationCount = inConsultationCount;
        this.cancellationsCount = cancellationsCount;
        this.totalRevenue = totalRevenue;
        this.outstandingBalance = outstandingBalance;
        this.lowStockCount = lowStockCount;
        this.activeDoctorsCount = activeDoctorsCount;
        this.weeklyAppointmentCounts = weeklyAppointmentCounts;
        this.todaysSchedule = todaysSchedule;
        this.lowStockMedications = lowStockMedications;
        this.recentActivity = recentActivity;
    }

    public int getTotalPatients() {
        return totalPatients;
    }

    public int getPatientsToday() {
        return patientsToday;
    }

    public int getAppointmentsToday() {
        return appointmentsToday;
    }

    public int getWaitingQueueCount() {
        return waitingQueueCount;
    }

    public int getCalledQueueCount() {
        return calledQueueCount;
    }

    public int getInConsultationCount() {
        return inConsultationCount;
    }

    public int getCancellationsCount() {
        return cancellationsCount;
    }

    public double getTotalRevenue() {
        return totalRevenue;
    }

    public double getOutstandingBalance() {
        return outstandingBalance;
    }

    public int getLowStockCount() {
        return lowStockCount;
    }

    public int getActiveDoctorsCount() {
        return activeDoctorsCount;
    }

    public Map<LocalDate, Integer> getWeeklyAppointmentCounts() {
        return weeklyAppointmentCounts;
    }

    public List<Appointment> getTodaysSchedule() {
        return todaysSchedule;
    }

    public List<Medication> getLowStockMedications() {
        return lowStockMedications;
    }

    public List<HospitalEvent> getRecentActivity() {
        return recentActivity;
    }
}
