# Smart Hospital Management System — UML Diagrams (9 Diagrams: 6 Required + 3 Bonus)

> **Course:** Alexandria University · Faculty of Engineering · Programming II (Fall 2026)  
> **Bonus Target:** 6 Required Diagrams + 3 Distinct Extra UML Types (Component, Package, Deployment) = **+2 Bonus Marks**.

---

## 1. Use Case Diagram (Required — Member 1)

```mermaid
flowchart LR
    Admin["Administrator"]
    Reception["Receptionist"]
    Doctor["Doctor"]
    Pharmacist["Pharmacist"]
    Accountant["Accountant"]

    subgraph SHMS["Smart Hospital Management System"]
        UC1(["Sign In / RBAC Session"])
        UC2(["Manage Patients & Search"])
        UC3(["Manage Doctors & Departments"])
        UC4(["Book / Reschedule / Cancel Appointment"])
        UC5(["Check-In Patient & Manage Live Queue"])
        UC6(["Conduct Consultation & Issue Prescription"])
        UC7(["Dispense Medication & Manage Inventory"])
        UC8(["Generate Invoices & Process Payments"])
        UC9(["View Live Dashboard & Export Reports"])
    end

    Admin --> UC1
    Admin --> UC2
    Admin --> UC3
    Admin --> UC4
    Admin --> UC5
    Admin --> UC6
    Admin --> UC7
    Admin --> UC8
    Admin --> UC9

    Reception --> UC1
    Reception --> UC2
    Reception --> UC4
    Reception --> UC5

    Doctor --> UC1
    Doctor --> UC2
    Doctor --> UC5
    Doctor --> UC6

    Pharmacist --> UC1
    Pharmacist --> UC7

    Accountant --> UC1
    Accountant --> UC8
    Accountant --> UC9
```

---

## 2. Consolidated Class Diagram (Required — Member 1 & Member 4)

```mermaid
classDiagram
    class Repository~T, ID~ {
        <<interface>>
        +save(T) T
        +findById(ID) Optional~T~
        +findAll() List~T~
        +deleteById(ID) boolean
    }
    class FileRepository~T, ID~ {
        -Path filePath
        -Path backupPath
        +save(T) T
        +reload() void
    }
    Repository <|.. FileRepository

    class User {
        <<abstract>>
        -String id
        -String username
        -Role role
        +hasPermission(Permission) boolean
        +getDefaultScreenKey() String
    }
    class UserFactory {
        <<abstract>>
        +createUser(UserAccount)* User
        +forRole(Role)$ UserFactory
    }
    UserFactory ..> User : creates (Factory Method)

    class PatientService {
        <<interface>>
        +registerPatient(...) Patient
        +updatePatient(...) Patient
        +search(query, bloodType) List~Patient~
    }
    class PatientServiceImpl
    class SecuredPatientServiceProxy {
        -PatientService delegate
        -UserSession session
    }
    PatientService <|.. PatientServiceImpl
    PatientService <|.. SecuredPatientServiceProxy
    SecuredPatientServiceProxy o--> PatientService : Proxy

    class Appointment {
        -String id
        -AppointmentStatus status
        +checkIn() void
        +startConsultation() void
        +complete() void
        +cancel() void
        +markNoShow() void
    }
    class AppointmentState {
        <<interface>>
        +checkIn(Appointment) void
        +startConsultation(Appointment) void
        +complete(Appointment) void
        +cancel(Appointment) void
        +markNoShow(Appointment) void
    }
    Appointment --> AppointmentState : State Pattern

    class HospitalEventBus {
        -List~HospitalEventListener~ listeners
        +subscribe(HospitalEventListener) void
        +publish(HospitalEvent) void
    }
    class HospitalEventListener {
        <<interface>>
        +onEvent(HospitalEvent) void
    }
    HospitalEventBus o--> HospitalEventListener : Observer Pattern

    class ConsultationRecord {
        -String id
        -String diagnosis
        -VitalSigns vitalSigns
        -List~LabTestRequest~ labTests
        +builder(...)$ Builder
    }
    class ConsultationFacade {
        +completeConsultation(...) ConsultationResult
    }
    ConsultationFacade --> ConsultationRecord : Builder Pattern
    ConsultationFacade --> AppointmentService
    ConsultationFacade --> PharmacyService
    ConsultationFacade --> QueueService
    ConsultationFacade --> InvoiceTrigger

    class Billable {
        <<interface>>
        +getItems() List~InvoiceItem~
        +getSubtotal() double
        +getDiscountAmount() double
        +getTotal() double
    }
    class BaseInvoiceBill
    class AbstractInvoiceDecorator {
        <<abstract>>
        #Billable wrapped
    }
    Billable <|.. BaseInvoiceBill
    Billable <|.. AbstractInvoiceDecorator
    AbstractInvoiceDecorator o--> Billable : Decorator Pattern

    class DiscountStrategy {
        <<interface>>
        +calculateDiscount(double) double
    }
    class PaymentStrategy {
        <<interface>>
        +processPayment(double, String) String
    }
    class BillingService {
        +generateInvoice(ConsultationRecord, DiscountStrategy) Invoice
        +recordPayment(String, double, PaymentStrategy, String) Invoice
    }
    BillingService ..|> InvoiceTrigger
    BillingService ..> Billable
    BillingService ..> DiscountStrategy : Strategy Pattern
    BillingService ..> PaymentStrategy : Strategy Pattern
```

---

## 3. State Diagram — Appointment Lifecycle (Required — Member 2)

```mermaid
stateDiagram-v2
    [*] --> BOOKED : bookAppointment()

    BOOKED --> BOOKED : rescheduleAppointment()
    BOOKED --> CHECKED_IN : checkIn()
    BOOKED --> CANCELLED : cancel()
    BOOKED --> NO_SHOW : markNoShow()

    CHECKED_IN --> IN_PROGRESS : startConsultation()
    CHECKED_IN --> CANCELLED : cancel()
    CHECKED_IN --> NO_SHOW : markNoShow() / 3 failed calls

    IN_PROGRESS --> COMPLETED : complete()

    COMPLETED --> [*]
    CANCELLED --> [*]
    NO_SHOW --> [*]

    note right of COMPLETED
        Terminal State:
        cancel(), checkIn(), reschedule()
        throw InvalidStateTransitionException
    end note
```

---

## 4. Sequence Diagram 1 — Appointment Booking & Queue Check-In (Required — Member 2)

```mermaid
sequenceDiagram
    actor Receptionist
    participant GUI as AppointmentSchedulePanel
    participant ApptSvc as AppointmentService
    participant DocSvc as DoctorReadOnlyService
    participant QueueSvc as QueueService
    participant Bus as HospitalEventBus
    participant QueueUI as LiveQueuePanel

    Receptionist->>GUI: Select Patient, Doctor, Date, Slot
    GUI->>ApptSvc: bookAppointment(patientId, doctorId, date, time, reason)
    ApptSvc->>DocSvc: getDoctorByIdOrThrow(doctorId)
    DocSvc-->>ApptSvc: Doctor (active, workingSchedule)
    ApptSvc->>ApptSvc: Validate working hours & no overlap
    ApptSvc->>Bus: publish(APPOINTMENT_BOOKED)
    ApptSvc-->>GUI: Appointment (BOOKED)

    Receptionist->>GUI: Click "Check-In to Queue" (Priority: URGENT)
    GUI->>QueueSvc: checkInPatient(appointmentId, URGENT)
    QueueSvc->>ApptSvc: checkInAppointment(appointmentId)
    ApptSvc->>ApptSvc: BookedState.checkIn() -> CHECKED_IN
    QueueSvc->>Bus: publish(QUEUE_UPDATED)
    Bus-->>QueueUI: onEvent(QUEUE_UPDATED) -> auto-refresh table
    QueueSvc-->>GUI: QueueToken (U-001)
```

---

## 5. Activity Diagram — Consultation & Pharmacy Dispensing Workflow (Required — Member 3)

```mermaid
flowchart TD
    Start([Doctor Opens Consultation Workspace]) --> Select[Select CHECKED_IN / IN_PROGRESS Appointment]
    Select --> Review[Review Patient Summary, Allergies & Previous Visits]
    Review --> Record[Record Vitals, Symptoms, Diagnosis, Lab Tests & Prescription]
    Record --> Complete[Click 'Complete Visit' -> ConsultationFacade]
    Complete --> Build[Build ConsultationRecord via Builder Pattern]
    Build --> SaveRec[Save ConsultationRecord to FileRepository]
    SaveRec --> HasRx{Medications Prescribed?}
    HasRx -- Yes --> IssueRx[Issue Prescription to PharmacyService]
    HasRx -- No --> CloseAppt[Complete Appointment & Queue Token]
    IssueRx --> CloseAppt
    CloseAppt --> GenInv[Trigger Invoice Creation via InvoiceTrigger]
    GenInv --> FailCheck{Any Step Failed?}
    FailCheck -- Yes --> Rollback[Rollback Consultation, Prescription, Appointment & Queue]
    Rollback --> ShowErr([Display Error Without Corrupting Data])
    FailCheck -- No --> PharmCheck[Pharmacist Reviews Pending Prescription]
    PharmCheck --> StockCheck{Sufficient Stock?}
    StockCheck -- No --> PartialOrReject{Partial Fulfill or Reject?}
    PartialOrReject -- Partial --> DeductPartial[Deduct Available Qty -> PARTIALLY_DISPENSED]
    PartialOrReject -- Reject --> RejectRx[Mark Prescription REJECTED]
    StockCheck -- Yes --> DeductFull[Deduct Full Qty -> DISPENSED]
    DeductPartial --> SyncInv[Sync Dispensed Meds to Invoice]
    DeductFull --> SyncInv
    SyncInv --> End([Ready for Billing & Payment])
    RejectRx --> End
```

---

## 6. Sequence Diagram 2 — Complete Consultation via Facade & Rollback (Required — Member 3)

```mermaid
sequenceDiagram
    actor Doctor
    participant UI as ConsultationWorkspacePanel
    participant Facade as ConsultationFacade
    participant ConSvc as ConsultationService
    participant PharmSvc as PharmacyService
    participant ApptSvc as AppointmentService
    participant Billing as InvoiceTrigger (BillingService)

    Doctor->>UI: Click "Complete Visit"
    UI->>Facade: completeConsultation(apptId, vitals, diagnosis, labs, rxItems)
    Facade->>ConSvc: saveRecord(ConsultationRecord.builder()...build())
    ConSvc-->>Facade: savedRecord (CON-1003)
    Facade->>PharmSvc: issuePrescription(...)
    PharmSvc-->>Facade: prescription (RX-1003)
    Facade->>ApptSvc: completeAppointment(apptId)
    Facade->>Billing: createInvoiceForConsultation(savedRecord)

    alt Invoice creation succeeds
        Billing-->>Facade: invoiceId (INV-1003)
        Facade-->>UI: ConsultationResult(record, rx, invoiceId)
    else Midway failure occurs
        Billing-->>Facade: throws RuntimeException
        Facade->>ApptSvc: restoreStatus(apptId, previousStatus)
        Facade->>PharmSvc: deletePrescription(RX-1003)
        Facade->>ConSvc: deleteRecord(CON-1003)
        Facade-->>UI: Propagate error cleanly (zero partial state)
    end
```

---

## 7. Component Diagram (Bonus #1 — Member 1)

```mermaid
flowchart TB
    subgraph Presentation["Presentation Component (FlatLaf Swing GUI)"]
        LoginUI["LoginFrame"]
        MainShell["MainFrame (RBAC Sidebar)"]
        DashUI["Dashboard & Reports UI"]
        ClinUI["Appointments, Queue & Consultation UI"]
        OpsUI["Patients, Doctors, Pharmacy & Billing UI"]
    end

    subgraph Security["Security & Access Control Component"]
        AuthComp["AuthService + UserFactory"]
        ProxyComp["RBAC Protection Proxies"]
    end

    subgraph Domain["Domain Services Component"]
        PatDoc["PatientService & DoctorService"]
        ApptQueue["AppointmentService (State) & QueueService"]
        ConPharm["ConsultationFacade (Builder) & PharmacyService"]
        BillDash["BillingService (Decorator/Strategy) & DashboardService"]
        EventBus["HospitalEventBus (Observer)"]
    end

    subgraph Persistence["Persistence Component"]
        RepoAPI["Repository<T, ID> Interface"]
        FileRepo["FileRepository<T, ID> (Atomic JSON + .bak)"]
    end

    LoginUI --> AuthComp
    MainShell --> DashUI
    MainShell --> ClinUI
    MainShell --> OpsUI
    OpsUI --> ProxyComp
    ProxyComp --> PatDoc
    ClinUI --> ApptQueue
    ClinUI --> ConPharm
    DashUI --> BillDash
    ApptQueue --> EventBus
    ConPharm --> EventBus
    BillDash --> EventBus
    EventBus -.-> MainShell
    EventBus -.-> DashUI
    PatDoc --> RepoAPI
    ApptQueue --> RepoAPI
    ConPharm --> RepoAPI
    BillDash --> RepoAPI
    RepoAPI --> FileRepo
```

---

## 8. Package Diagram — Layered Architecture (Bonus #2 — Member 3)

```mermaid
flowchart TB
    subgraph UILayer["Presentation Layer"]
        gui["com.hospital.gui"]
    end

    subgraph CoreLayer["Composition & Event Layer"]
        core["com.hospital.core"]
    end

    subgraph FeatureLayer["Domain & Service Packages"]
        auth["com.hospital.auth"]
        patient["com.hospital.patient"]
        doctor["com.hospital.doctor"]
        appointment["com.hospital.appointment"]
        queue["com.hospital.queue"]
        consultation["com.hospital.consultation"]
        pharmacy["com.hospital.pharmacy"]
        billing["com.hospital.billing"]
        dashboard["com.hospital.dashboard"]
        reports["com.hospital.reports"]
    end

    subgraph InfraLayer["Infrastructure & Shared Contracts"]
        persistence["com.hospital.persistence"]
        exception["com.hospital.exception"]
        util["com.hospital.util"]
    end

    gui --> core
    gui --> FeatureLayer
    core --> FeatureLayer
    core --> persistence
    FeatureLayer --> persistence
    FeatureLayer --> exception
    FeatureLayer --> util
    persistence --> exception
```

---

## 9. Deployment Diagram — Desktop Client & Local File Storage (Bonus #3 — Member 4)

```mermaid
flowchart LR
    subgraph Workstation["Hospital Staff Workstation (Linux / Windows / macOS)"]
        subgraph JVM["Java 17+ Runtime Environment (JRE)"]
            JAR["SmartHospitalManagementSystem.jar\n(Fat JAR: App + FlatLaf 3.5.4 + Gson 2.11.0)"]
            Swing["Java Swing / AWT Desktop Window"]
            Services["In-Process Domain Services & Proxies"]
            JAR --> Swing
            JAR --> Services
        end

        subgraph LocalFS["Local Filesystem (./data/)"]
            JSON["Primary JSON Stores\n(users, patients, doctors, appointments,\nqueue, medications, prescriptions,\nconsultations, invoices)"]
            BAK["Automatic Backups (*.json.bak)\n& Atomic Temp Files (*.tmp)"]
            CSV["Exported CSV Reports\n(User-Selected Directory)"]
        end

        Services -- "Atomic Write / Safe Read" --> JSON
        Services -- "Backup & Corruption Recovery" --> BAK
        Services -- "CSV Export" --> CSV
    end
```
