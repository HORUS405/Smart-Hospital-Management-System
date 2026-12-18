# Smart Hospital Management System — Technical Project Report

**Alexandria University · Faculty of Engineering · Programming II (Fall 2026)**  
**Deliverable:** Full Vertical-Slice Architecture, 8 Design Patterns (+2 Bonus), 9 UML Diagrams (+2 Bonus), SOLID Principles, Exception & Failure Recovery Strategy, and Verification Results.

---

## 1. Project Overview & Problem Description

Hospitals coordinate tightly coupled daily operations across registration desks, outpatient clinics, pharmacies, and billing offices. Paper logs or disconnected spreadsheets lead to double-booked doctors, lost patient histories, medication stock-outs, unbilled treatments, and unauthorized access to sensitive records.

The **Smart Hospital Management System (SHMS)** solves these challenges with a unified, layered Java desktop application backed by resilient JSON file persistence and a modern FlatLaf Swing interface. Five distinct hospital roles (**Administrator**, **Receptionist**, **Doctor**, **Pharmacist**, **Accountant**) interact only with screens and actions permitted by their role.

---

## 2. System Requirements & Actors

| Actor | Primary Responsibilities | Permitted Screens |
| :--- | :--- | :--- |
| **Administrator** | Full system oversight, doctor & department management, analytics | All 9 screens |
| **Receptionist** | Patient registration/search, appointment booking/rescheduling/cancellation, queue check-in | Dashboard, Patients, Doctors, Appointments, Live Queue, Billing (view) |
| **Doctor** | Calling patients, reviewing allergies/history, recording vitals & diagnosis, issuing prescriptions | Dashboard, Patients (view), Doctors (view), Appointments (view), Live Queue, Consultation Workspace, Pharmacy (view) |
| **Pharmacist** | Reviewing pending prescriptions, full/partial dispensing or rejection, restocking & low-stock monitoring | Dashboard, Patients (view), Pharmacy & Inventory |
| **Accountant** | Invoice management, applying discount strategies, recording full/partial payments, financial reporting | Dashboard, Patients (view), Billing & Invoices, Reports & Analytics |

---

## 3. Architecture & Package Organization

The project enforces strict separation between Presentation (`gui`), Composition (`core`), Domain Services (feature packages), Persistence (`persistence`), and Cross-Cutting Contracts (`exception`, `util`). **GUI classes never read or write files directly.**

```text
com.hospital
├── Main.java                # FlatLaf bootstrap & startup recovery notice
├── core                     # ApplicationContext (DI Composition Root), HospitalEventBus, SampleDataSeeder
├── persistence              # Repository<T, ID>, FileRepository<T, ID>, GsonProvider
├── auth                     # Role, Permission, UserAccount, User, UserFactory, UserSession, AuthService
├── patient                  # Patient, PatientReadOnlyService, PatientService, PatientServiceImpl, SecuredPatientServiceProxy
├── doctor                   # Department, WorkingHours, Doctor, DoctorReadOnlyService, DoctorService, SecuredDoctorServiceProxy
├── appointment              # Appointment, AppointmentStatus, AppointmentState, AppointmentService
├── queue                    # QueueToken, QueuePriority, QueueStatus, QueueService
├── consultation             # VitalSigns, LabTestRequest, ConsultationRecord (Builder), ConsultationService, ConsultationFacade, InvoiceTrigger
├── pharmacy                 # Medication, Prescription, PrescriptionItem, DispenseRecord, DispensedItemProvider, PharmacyService
├── billing                  # Invoice, InvoiceItem, PaymentRecord, Billable, InvoiceDecorators, DiscountStrategy, PaymentStrategy, BillingService
├── dashboard                # DashboardMetrics, DashboardService
├── reports                  # HospitalReport, ReportService
├── exception                # HospitalException + 5 standardized custom exceptions
├── util                     # IdGenerator, ValidationUtil, DateTimeUtil, HospitalEvent
└── gui                      # Theme, LoginFrame, MainFrame, + 9 Swing workspace panels
```

---

## 4. Design Patterns Justification (8 Patterns: 5 Required + 3 Bonus)

> Note: **Singleton is intentionally excluded**; dependencies are wired explicitly through `ApplicationContext` using constructor injection.

| # | Pattern | Category | Bonus? | Implementation Classes | Why It Fits |
| :---: | :--- | :--- | :---: | :--- | :--- |
| 1 | **Factory Method** | Creational | Required | `UserFactory` + 5 role subclasses (`AdminUserFactory`, etc.) | Encapsulates instantiation of role-specific `User` objects with tailored `Permission` sets and default landing screens. |
| 2 | **Proxy** | Structural | **Bonus** | `SecuredPatientServiceProxy`, `SecuredDoctorServiceProxy` | Intercepts service calls to verify RBAC permissions before executing restricted operations, keeping domain logic clean of security checks. |
| 3 | **State** | Behavioral | Required | `AppointmentState` (`BookedState`, `CheckedInState`, `InProgressState`, `CompletedState`, `CancelledState`, `NoShowState`) | Eliminates fragile `if/else` chains and enforces strict appointment transition rules (e.g., blocking cancellation of `COMPLETED` visits). |
| 4 | **Observer** | Behavioral | Required | `HospitalEventBus`, `HospitalEventListener`, `LiveQueuePanel`, `OverviewDashboardPanel`, `MainFrame` | Decouples domain services from Swing panels so queue changes, appointments, low-stock alerts, and payments refresh the UI automatically. |
| 5 | **Facade** | Structural | Required | `ConsultationFacade` | Simplifies the complex 4-step "Complete Visit" workflow (save record → issue prescription → complete appointment/queue → create invoice) behind one transactional method with rollback. |
| 6 | **Builder** | Creational | **Bonus** | `ConsultationRecord.Builder` | Cleanly constructs medical records with 4 required identifiers and many optional clinical fields (vitals, symptoms, notes, lab tests, follow-up date). |
| 7 | **Decorator** | Structural | **Bonus** | `Billable`, `BaseInvoiceBill`, `ConsultationFeeDecorator`, `LabTestChargeDecorator`, `MedicationChargeDecorator`, `DiscountDecorator` | Dynamically stacks variable hospital charges onto a base invoice without subclass explosion. |
| 8 | **Strategy** | Behavioral | Required | `DiscountStrategy` (4 strategies), `PaymentStrategy` (4 strategies) | Makes discount policies (Insurance, Senior, Percentage, None) and payment methods (Cash, Card, Insurance, Mobile Wallet) interchangeable at runtime. |

---

## 5. SOLID Principles Applied

1. **Single Responsibility Principle (SRP)**: Input validation lives in `ValidationUtil`, ID generation in `IdGenerator`, JSON I/O in `FileRepository`, and each domain module isolates its own business rules.
2. **Open/Closed Principle (OCP)**: New appointment states, discount rules, payment methods, or invoice decorators can be added as new classes without modifying existing logic.
3. **Liskov Substitution Principle (LSP)**: Every `DiscountStrategy` guarantees a discount in `[0, subtotal]` and every `PaymentStrategy` validates positive amounts and returns a normalized confirmation string, allowing seamless substitution in `BillingService`.
4. **Interface Segregation Principle (ISP)**: Cross-module dependencies use narrow interfaces — `PatientReadOnlyService`, `DoctorReadOnlyService`, `DispensedItemProvider`, and `InvoiceTrigger` — rather than fat service classes.
5. **Dependency Inversion Principle (DIP)**: High-level services depend on the generic `Repository<T, ID>` abstraction and service interfaces injected through `ApplicationContext`.

---

## 6. Exception Handling, Scenario 1 & Scenario 2 Resilience

All domain errors extend `HospitalException` using 5 standardized exceptions in `com.hospital.exception`:
- `ValidationException`: invalid inputs, duplicate patient National ID/phone, inactive doctor, outside working hours, double-booking overlap, negative/zero/overpayment.
- `UnauthorizedActionException`: RBAC Protection Proxy denials and invalid login credentials.
- `InvalidStateTransitionException`: illegal appointment/prescription/invoice transitions (e.g., cancelling a `COMPLETED` appointment or paying a `PAID` invoice).
- `InsufficientStockException`: dispensing unavailable or insufficient pharmacy stock.
- `DataPersistenceException`: disk write/read failures.

### Scenario 2: File Failure Recovery & Multi-Step Rollback
- **Atomic File Writes & `.bak` Recovery (`FileRepository`)**: Data is written to `<file>.tmp` first, the last known good file is copied to `<file>.bak`, and `<file>.tmp` is moved into place. If a primary JSON file is corrupted on disk, `FileRepository` quarantines it (`*.corrupt.<timestamp>`) and automatically restores data from `.bak` while surfacing a non-crashing recovery notice on startup. If a disk write fails, in-memory state rolls back cleanly.
- **Facade Rollback (`ConsultationFacade`)**: If any step during `completeConsultation` fails midway (for example, invoice generation throws an exception), the facade restores the original appointment and queue statuses, deletes any issued prescription, and deletes the saved consultation record so zero partial state persists.

---

## 7. UML Diagrams Index (9 Diagrams: 6 Required + 3 Bonus)

All 9 UML diagrams are documented in [docs/uml/UML_DIAGRAMS.md](uml/UML_DIAGRAMS.md):
1. Use Case Diagram *(Required — Member 1)*
2. Consolidated Class Diagram *(Required — Member 1 & 4)*
3. State Diagram — Appointment Lifecycle *(Required — Member 2)*
4. Sequence Diagram 1 — Booking & Queue Check-In *(Required — Member 2)*
5. Activity Diagram — Consultation & Pharmacy Workflow *(Required — Member 3)*
6. Sequence Diagram 2 — ConsultationFacade & Rollback *(Required — Member 3)*
7. **Component Diagram** *(Bonus #1 — Member 1)*
8. **Package Diagram** *(Bonus #2 — Member 3)*
9. **Deployment Diagram** *(Bonus #3 — Member 4)*

---

## 8. Testing Strategy & Verified Results

Executed via Maven Surefire (`mvn test`) with JUnit 5:

| Test Suite | Tests | Passed | Coverage Highlights |
| :--- | :---: | :---: | :--- |
| `Member1AuthPersistencePatientDoctorTest` | 6 | 6 | Factory Method, RBAC Proxy denial, duplicate patient prevention, doctor deactivation, Scenario 2 corruption recovery & write-failure rollback |
| `Member2AppointmentQueueTest` | 3 | 3 | Nonexistent patient, inactive doctor, outside working hours, double-booking conflict, State transitions, Observer events, priority queue & 3-call no-show escalation |
| `Member3ConsultationPharmacyTest` | 4 | 4 | Builder validation, ConsultationFacade end-to-end flow, midway failure rollback, partial/full dispensing, sequential stock consistency, `InsufficientStockException` |
| `Member4BillingDashboardReportsTest` | 3 | 3 | Decorator charge stacking, Strategy LSP substitution, negative/zero/overpayment rejection, `UNPAID` → `PARTIALLY_PAID` → `PAID`, Dashboard & Report CSV verification |
| **Total** | **16** | **16** | **100% Pass Rate (0 Failures, 0 Errors)** |

---

## 9. Team Contribution Summary (4-Member Vertical Slices)

- **Member 1**: `core`, `auth`, `persistence`, `patient`, `doctor` — Factory Method, Proxy (Bonus), SRP/DIP, Login & Main Shell, Patient & Doctor GUIs, Use Case & Component (Bonus) UMLs, README & JAR build.
- **Member 2**: `appointment`, `queue` — State, Observer, OCP, Appointment Scheduling & Live Queue GUIs, State & Sequence 1 UMLs.
- **Member 3**: `consultation`, `pharmacy` — Facade, Builder (Bonus), ISP, Consultation Workspace & Pharmacy Inventory GUIs, Rollback strategy, Activity, Sequence 2 & Package (Bonus) UMLs.
- **Member 4**: `billing`, `dashboard`, `reports` — Decorator (Bonus), Strategy, LSP, Billing, Overview Dashboard & Reports GUIs, Consolidated Class & Deployment (Bonus) UMLs, Final Report.
