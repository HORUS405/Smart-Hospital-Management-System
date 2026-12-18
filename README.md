# Smart Hospital Management System

**Alexandria University · Faculty of Engineering · Programming II (Fall 2026)**

A complete, layered, role-based Java desktop application for hospital clinical and administrative operations — featuring a modern **FlatLaf Swing GUI**, **JSON file-based persistence with automatic backup & corruption recovery**, **8 GoF Design Patterns (5 Required + 3 Bonus, excluding Singleton)**, all **5 SOLID principles**, **16 JUnit 5 unit & integration tests**, **9 UML Diagrams (6 Required + 3 Bonus)**, and a comprehensive **Technical Project Report**.

---

## Key Features by Functional Module

| Module | Owner Slice | Capabilities |
| :--- | :--- | :--- |
| **Auth, Roles & Persistence** | Member 1 | 5 roles (`Administrator`, `Receptionist`, `Doctor`, `Pharmacist`, `Accountant`), SHA-256 password hashing, RBAC Protection Proxy, generic `Repository<T, ID>` with atomic writes & `.bak` corruption recovery |
| **Patient & Doctor Mgmt** | Member 1 | Unique IDs (`PAT-XXXX`, `DOC-XXXX`, `DEP-XXXX`), duplicate prevention (National ID & phone), multi-criteria search, working schedules, slot durations, consultation fees, doctor deactivation, extensible departments |
| **Appointments & Live Queue** | Member 2 | Slot discovery against working hours, double-booking overlap prevention, strict State lifecycle (`BOOKED`, `CHECKED_IN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`, `NO_SHOW`), priority queue (`EMERGENCY` > `URGENT` > `NORMAL`), calling next patient, non-responding recall/no-show escalation, Observer live updates |
| **Consultations & Pharmacy** | Member 3 | Patient medical history & allergy alerts, Builder-assembled `ConsultationRecord` (vitals, symptoms, diagnosis, notes, lab tests), unified `ConsultationFacade` with **midway failure rollback**, pending prescriptions queue, stock checks, partial/full dispensing, rejection, automatic stock deduction & low-stock alerts |
| **Billing, Dashboard & Reports** | Member 4 | Decorator-composed invoices (consultation + lab tests + dispensed medications + discounts), Strategy pattern for discounts & payment methods, full/partial payments (`UNPAID` → `PARTIALLY_PAID` → `PAID`), overpayment protection, live KPI Dashboard with Java2D weekly chart, filterable activity feed, and CSV-exportable Reports |

---

## Architecture, Design Patterns & SOLID Summary

### 8 Design Patterns (5 Required + 3 Bonus — Excluding Singleton)
1. **Factory Method (Creational)** — `com.hospital.auth.UserFactory` creates role-specific `User` subclasses (`AdminUser`, `ReceptionistUser`, `DoctorUser`, `PharmacistUser`, `AccountantUser`).
2. **Proxy (Structural, Bonus)** — `SecuredPatientServiceProxy` & `SecuredDoctorServiceProxy` enforce RBAC permissions before delegating restricted calls.
3. **State (Behavioral)** — `com.hospital.appointment.AppointmentState` enforces valid/invalid appointment lifecycle transitions.
4. **Observer (Behavioral)** — `com.hospital.core.HospitalEventBus` & `HospitalEventListener` push real-time updates to the Live Queue GUI, Overview Dashboard, and Status Bar.
5. **Facade (Structural)** — `com.hospital.consultation.ConsultationFacade` unifies saving medical records, issuing prescriptions, completing appointments/queue tokens, and triggering billing with automatic rollback.
6. **Builder (Creational, Bonus)** — `ConsultationRecord.Builder` constructs validated, optional-rich consultation records cleanly.
7. **Decorator (Structural, Bonus)** — `com.hospital.billing.InvoiceDecorators` (`ConsultationFeeDecorator`, `LabTestChargeDecorator`, `MedicationChargeDecorator`, `DiscountDecorator`) dynamically compose invoice charges.
8. **Strategy (Behavioral)** — `DiscountStrategy` & `PaymentStrategy` provide interchangeable discount rules and payment processors.

### SOLID Principles
- **SRP**: Dedicated services (`AuthService`, `PatientServiceImpl`, `AppointmentService`, `PharmacyService`, `BillingService`) and `ValidationUtil`.
- **OCP**: Adding new `AppointmentState`, `DiscountStrategy`, `PaymentStrategy`, or `InvoiceDecorator` types requires zero changes to existing classes.
- **LSP**: All `DiscountStrategy` and `PaymentStrategy` implementations honor their base contracts interchangeably.
- **ISP**: Narrow cross-module interfaces (`PatientReadOnlyService`, `DoctorReadOnlyService`, `DispensedItemProvider`, `InvoiceTrigger`).
- **DIP**: Services depend on `Repository<T, ID>` and service interfaces wired by constructor injection in `ApplicationContext` (no Singleton).

---

## Prerequisites & Running the Application

- **Java 17+** (tested on OpenJDK 17–25)
- **Maven 3.8+**

### Build, Test & Package Executable Fat JAR
```bash
mvn clean package
```

### Run the Application
```bash
java -jar target/SmartHospitalManagementSystem.jar
```

On first launch, realistic demo data is automatically seeded into `./data/*.json`.

---

## Demo Login Credentials (All 5 Roles)

The Login screen includes one-click **Quick Fill Demo Role** buttons, or you can enter:

| Role | Username | Password |
| :--- | :--- | :--- |
| **Administrator** | `admin` | `admin123` |
| **Receptionist** | `reception` | `rec123` |
| **Doctor** | `doctor` | `doc123` |
| **Pharmacist** | `pharmacist` | `pharm123` |
| **Accountant** | `accountant` | `acc123` |

---

## Project Deliverables & Documentation

- **Source Code:** `src/main/java/com/hospital/`
- **Unit & Integration Tests:** `src/test/java/com/hospital/` (`mvn test` — 16/16 tests passing)
- **Executable Fat JAR:** `target/SmartHospitalManagementSystem.jar`
- **9 UML Diagrams (6 Required + 3 Bonus):** [docs/uml/UML_DIAGRAMS.md](docs/uml/UML_DIAGRAMS.md)
- **Full Technical Project Report:** [docs/PROJECT_REPORT.md](docs/PROJECT_REPORT.md)
