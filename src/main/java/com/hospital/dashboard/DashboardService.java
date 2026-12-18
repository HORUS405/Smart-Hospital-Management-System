package com.hospital.dashboard;

import com.hospital.appointment.Appointment;
import com.hospital.appointment.AppointmentService;
import com.hospital.appointment.AppointmentStatus;
import com.hospital.billing.BillingService;
import com.hospital.core.HospitalEventBus;
import com.hospital.doctor.DoctorReadOnlyService;
import com.hospital.patient.PatientReadOnlyService;
import com.hospital.pharmacy.DispensedItemProvider;
import com.hospital.pharmacy.Medication;
import com.hospital.queue.QueueService;
import com.hospital.queue.QueueStatus;
import com.hospital.util.HospitalEvent;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Aggregates live hospital operational metrics from read-only service contracts (Member 4).
 */
public class DashboardService {
    private final PatientReadOnlyService patientService;
    private final DoctorReadOnlyService doctorService;
    private final AppointmentService appointmentService;
    private final QueueService queueService;
    private final DispensedItemProvider pharmacyProvider;
    private final BillingService billingService;
    private final HospitalEventBus eventBus;

    public DashboardService(PatientReadOnlyService patientService,
                            DoctorReadOnlyService doctorService,
                            AppointmentService appointmentService,
                            QueueService queueService,
                            DispensedItemProvider pharmacyProvider,
                            BillingService billingService,
                            HospitalEventBus eventBus) {
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.appointmentService = appointmentService;
        this.queueService = queueService;
        this.pharmacyProvider = pharmacyProvider;
        this.billingService = billingService;
        this.eventBus = eventBus;
    }

    public DashboardMetrics getLiveMetrics(String activityCategoryFilter, boolean newestFirst) {
        LocalDate today = LocalDate.now();
        int totalPatients = patientService.findAll().size();
        List<Appointment> todaysAppointments = appointmentService.findByDate(today);
        int patientsToday = (int) todaysAppointments.stream()
                .map(Appointment::getPatientId)
                .distinct()
                .count();
        int cancellations = (int) appointmentService.findAll().stream()
                .filter(a -> a.getStatus() == AppointmentStatus.CANCELLED)
                .count();

        int waiting = (int) queueService.countByStatus(QueueStatus.WAITING);
        int called = (int) queueService.countByStatus(QueueStatus.CALLED);
        int inConsult = (int) queueService.countByStatus(QueueStatus.IN_CONSULTATION);

        double revenue = billingService.getTotalRevenueCollected();
        double outstanding = billingService.getTotalOutstandingBalance();

        List<Medication> lowStock = pharmacyProvider.findLowStockMedications();
        int activeDoctors = doctorService.findActiveDoctors().size();

        Map<LocalDate, Integer> weeklyCounts = new LinkedHashMap<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            weeklyCounts.put(day, appointmentService.findByDate(day).size());
        }

        List<HospitalEvent> filteredActivity = eventBus.getRecentEvents().stream()
                .filter(e -> activityCategoryFilter == null
                        || activityCategoryFilter.isBlank()
                        || "All".equalsIgnoreCase(activityCategoryFilter)
                        || activityCategoryFilter.equalsIgnoreCase(e.getCategory()))
                .sorted(newestFirst
                        ? Comparator.comparing(HospitalEvent::getTimestamp).reversed()
                        : Comparator.comparing(HospitalEvent::getTimestamp))
                .collect(Collectors.toList());

        return new DashboardMetrics(
                totalPatients, patientsToday, todaysAppointments.size(),
                waiting, called, inConsult, cancellations,
                revenue, outstanding, lowStock.size(), activeDoctors,
                weeklyCounts, todaysAppointments, lowStock, filteredActivity
        );
    }
}
