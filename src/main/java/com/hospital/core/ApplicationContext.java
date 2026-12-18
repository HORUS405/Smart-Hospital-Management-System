package com.hospital.core;

import com.hospital.appointment.Appointment;
import com.hospital.appointment.AppointmentService;
import com.hospital.auth.AuthService;
import com.hospital.auth.UserAccount;
import com.hospital.auth.UserSession;
import com.hospital.billing.BillingService;
import com.hospital.billing.Invoice;
import com.hospital.consultation.ConsultationFacade;
import com.hospital.consultation.ConsultationRecord;
import com.hospital.consultation.ConsultationService;
import com.hospital.dashboard.DashboardService;
import com.hospital.doctor.Department;
import com.hospital.doctor.Doctor;
import com.hospital.doctor.DoctorService;
import com.hospital.doctor.DoctorServiceImpl;
import com.hospital.doctor.SecuredDoctorServiceProxy;
import com.hospital.patient.Patient;
import com.hospital.patient.PatientService;
import com.hospital.patient.PatientServiceImpl;
import com.hospital.patient.SecuredPatientServiceProxy;
import com.hospital.persistence.FileRepository;
import com.hospital.pharmacy.DispenseRecord;
import com.hospital.pharmacy.Medication;
import com.hospital.pharmacy.PharmacyService;
import com.hospital.pharmacy.Prescription;
import com.hospital.queue.QueueService;
import com.hospital.queue.QueueToken;
import com.hospital.reports.ReportService;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Composition Root (Dependency Inversion Principle - DIP):
 * Instantiates and wires all repositories, domain services, RBAC Protection Proxies,
 * Facade, and Observer EventBus without using the Singleton pattern.
 */
public class ApplicationContext {
    private final Path dataDirectory;
    private final UserSession session;
    private final HospitalEventBus eventBus;

    private final AuthService authService;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final AppointmentService appointmentService;
    private final QueueService queueService;
    private final PharmacyService pharmacyService;
    private final ConsultationService consultationService;
    private final BillingService billingService;
    private final ConsultationFacade consultationFacade;
    private final DashboardService dashboardService;
    private final ReportService reportService;

    private final List<String> startupRecoveryWarnings = new ArrayList<>();

    public ApplicationContext(Path dataDirectory, boolean seedDemoDataIfEmpty) {
        this.dataDirectory = dataDirectory;
        this.session = new UserSession();
        this.eventBus = new HospitalEventBus();

        FileRepository<UserAccount, String> userRepo =
                new FileRepository<>(dataDirectory.resolve("users.json"), UserAccount.class, UserAccount::getId);
        FileRepository<Patient, String> patientRepo =
                new FileRepository<>(dataDirectory.resolve("patients.json"), Patient.class, Patient::getId);
        FileRepository<Department, String> departmentRepo =
                new FileRepository<>(dataDirectory.resolve("departments.json"), Department.class, Department::getId);
        FileRepository<Doctor, String> doctorRepo =
                new FileRepository<>(dataDirectory.resolve("doctors.json"), Doctor.class, Doctor::getId);
        FileRepository<Appointment, String> appointmentRepo =
                new FileRepository<>(dataDirectory.resolve("appointments.json"), Appointment.class, Appointment::getId);
        FileRepository<QueueToken, String> queueRepo =
                new FileRepository<>(dataDirectory.resolve("queue.json"), QueueToken.class, QueueToken::getId);
        FileRepository<Medication, String> medicationRepo =
                new FileRepository<>(dataDirectory.resolve("medications.json"), Medication.class, Medication::getId);
        FileRepository<Prescription, String> prescriptionRepo =
                new FileRepository<>(dataDirectory.resolve("prescriptions.json"), Prescription.class, Prescription::getId);
        FileRepository<DispenseRecord, String> dispenseRepo =
                new FileRepository<>(dataDirectory.resolve("dispense_records.json"), DispenseRecord.class, DispenseRecord::getId);
        FileRepository<ConsultationRecord, String> consultationRepo =
                new FileRepository<>(dataDirectory.resolve("consultations.json"), ConsultationRecord.class, ConsultationRecord::getId);
        FileRepository<Invoice, String> invoiceRepo =
                new FileRepository<>(dataDirectory.resolve("invoices.json"), Invoice.class, Invoice::getId);

        collectWarnings(userRepo, patientRepo, departmentRepo, doctorRepo, appointmentRepo,
                queueRepo, medicationRepo, prescriptionRepo, dispenseRepo, consultationRepo, invoiceRepo);

        this.authService = new AuthService(userRepo, session);

        // Real services wrapped by RBAC Protection Proxies (Proxy Pattern - Bonus)
        PatientService rawPatientService = new PatientServiceImpl(patientRepo, eventBus, session);
        this.patientService = new SecuredPatientServiceProxy(rawPatientService, session);

        DoctorService rawDoctorService = new DoctorServiceImpl(doctorRepo, departmentRepo, eventBus, session);
        this.doctorService = new SecuredDoctorServiceProxy(rawDoctorService, session);

        // Internal read-only references use raw services for background/cross-module lookups
        this.appointmentService = new AppointmentService(appointmentRepo, rawPatientService, rawDoctorService, eventBus, session);
        this.queueService = new QueueService(queueRepo, appointmentService, eventBus, session);
        this.pharmacyService = new PharmacyService(medicationRepo, prescriptionRepo, dispenseRepo, eventBus, session);
        this.consultationService = new ConsultationService(consultationRepo);
        this.billingService = new BillingService(invoiceRepo, rawDoctorService, pharmacyService, eventBus, session);
        this.consultationFacade = new ConsultationFacade(
                consultationService, pharmacyService, appointmentService, queueService, billingService, eventBus, session);
        this.dashboardService = new DashboardService(
                rawPatientService, rawDoctorService, appointmentService, queueService, pharmacyService, billingService, eventBus);
        this.reportService = new ReportService(
                rawPatientService, rawDoctorService, appointmentService, pharmacyService, billingService);

        if (seedDemoDataIfEmpty && userRepo.count() == 0) {
            SampleDataSeeder.seed(this, rawPatientService, rawDoctorService);
        }
    }

    private void collectWarnings(FileRepository<?, ?>... repos) {
        for (FileRepository<?, ?> repo : repos) {
            if (repo.getLastRecoveryWarning() != null) {
                startupRecoveryWarnings.add(repo.getLastRecoveryWarning());
            }
        }
    }

    public Path getDataDirectory() {
        return dataDirectory;
    }

    public UserSession getSession() {
        return session;
    }

    public HospitalEventBus getEventBus() {
        return eventBus;
    }

    public AuthService getAuthService() {
        return authService;
    }

    public PatientService getPatientService() {
        return patientService;
    }

    public DoctorService getDoctorService() {
        return doctorService;
    }

    public AppointmentService getAppointmentService() {
        return appointmentService;
    }

    public QueueService getQueueService() {
        return queueService;
    }

    public PharmacyService getPharmacyService() {
        return pharmacyService;
    }

    public ConsultationService getConsultationService() {
        return consultationService;
    }

    public BillingService getBillingService() {
        return billingService;
    }

    public ConsultationFacade getConsultationFacade() {
        return consultationFacade;
    }

    public DashboardService getDashboardService() {
        return dashboardService;
    }

    public ReportService getReportService() {
        return reportService;
    }

    public List<String> getStartupRecoveryWarnings() {
        return startupRecoveryWarnings;
    }
}
