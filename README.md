# Hospital Appointment Management System

A unified Java project implementing **CO1, CO2, and CO3** Software Engineering / Object-Oriented Design principles in a single cohesive architecture.

## Architecture Overview

- **CO1 (Domain Modeling & Encapsulation)**
  - `com.hospital.domain.value`: Immutable `Money` (`BigDecimal` + `Currency`), strongly typed IDs (`PatientId`, `DoctorId`, `DepartmentId`, `AppointmentId`, `BillId`), `TimeSlot`, and `ContactInfo`.
  - `com.hospital.domain.entity`: `Department`, `Patient`, `Doctor`, `Appointment`, `ConsultationBill`, `Specialization`, `AppointmentType`, `AppointmentStatus`.
  - UML Class Diagram: [`docs/UML_Class_Diagram.md`](docs/UML_Class_Diagram.md).

- **CO2 (Behavioural Contracts & LSP)**
  - `com.hospital.contract`: `Contracts` helper (`require`, `ensure`, `invariant`) throwing `PreconditionException`, `PostconditionException`, and `InvariantException`.
  - `com.hospital.policy` & `com.hospital.port.NotificationChannel`: Polymorphic LSP-compliant implementations (`FeeCalculationPolicy`, `SchedulingRule`, `NotificationChannel`).

- **CO3 (SOLID Principles, DIP & Design Patterns)**
  - `com.hospital.legacy.MonolithicHospitalManager`: Before-refactoring God Class baseline for comparison.
  - `com.hospital.port` & `com.hospital.adapter`: Fine-grained ISP/DIP ports and in-memory/console adapters.
  - `com.hospital.pattern`: Strategy (`FeeCalculationPolicy`), Decorator (`HospitalGstTaxDecorator`), Factory (`AppointmentFactory`), Observer (`AppointmentEvent`, `AuditLogObserver`, `PatientNotificationObserver`).
  - `com.hospital.service` & `com.hospital.facade`: Cohesive SRP services and `HospitalAppointmentFacade` (with payment-failure rollback).

## Compile and Run (Single Command)

Run the interactive **menu-driven program** using [run.bat](run.bat) (see [HOW_TO_RUN.md](HOW_TO_RUN.md) for all options):

```powershell
.\run.bat        # Interactive menu-driven program
.\run.bat test   # Run all 13 CO1 + CO2 + CO3 automated tests
.\run.bat demo   # Run non-interactive demo walkthrough
```

this is our team project.
