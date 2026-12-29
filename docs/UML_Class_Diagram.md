# Hospital Appointment Management System — Unified Architecture & UML Diagram

This single Java project implements all **CO1, CO2, and CO3** Software Engineering / Object-Oriented Design concepts in one cohesive codebase under `src/main/java/com/hospital/`.

---

## 1. Unified UML Class Diagram

```mermaid
classDiagram
    direction TB

    namespace Domain_Values_CO1 {
        class Money {
            <<ValueObject>>
            -final long minorUnits
            -final Currency currency
            +inr(long)$ Money
            +plus(Money) Money
            +minus(Money) Money
            +times(BigDecimal) Money
            +allocate(int) List~Money~
        }
        class PatientId { <<TypedID>> }
        class DoctorId { <<TypedID>> }
        class DepartmentId { <<TypedID>> }
        class AppointmentId { <<TypedID>> }
        class BillId { <<TypedID>> }
        class TimeSlot {
            <<ValueObject>>
            -LocalDate date
            -LocalTime startTime
            -LocalTime endTime
            +overlapsWith(TimeSlot) boolean
        }
        class ContactInfo { <<ValueObject>> }
    }

    namespace Domain_Entities_CO1_CO2 {
        class Department {
            -final DepartmentId id
            -String name
            -int floorNumber
            -List~DoctorId~ assignedDoctors
            +assignDoctor(DoctorId) void
        }
        class Patient {
            -final PatientId id
            -String fullName
            -LocalDate dateOfBirth
            -boolean insured
            -List~String~ allergies
            +getAgeOn(LocalDate) int
            +isSeniorCitizenOn(LocalDate) boolean
        }
        class Doctor {
            -final DoctorId id
            -Specialization specialization
            -DepartmentId departmentId
            -Money baseConsultationFee
            -List~TimeSlot~ reservedSlots
            +reserveSlot(TimeSlot) void
            +releaseSlot(TimeSlot) void
        }
        class AppointmentState {
            <<Sealed Interface>>
            Requested
            Confirmed
            Completed
            Cancelled
            NoShow
        }
        class Appointment {
            -final AppointmentId id
            -AppointmentType type
            -TimeSlot slot
            -AppointmentState state
            +confirm() void
            +reschedule(TimeSlot) void
            +complete(String) void
            +cancel(String) void
        }
        class ConsultationBill {
            <<Immutable>>
            -final BillId billId
            -final Money netPayable
            -final String pricingSummary
            -final String paymentTransactionId
        }
    }

    namespace Contracts_CO2 {
        class Contracts {
            <<Utility>>
            +require(boolean, String)$ void
            +ensure(boolean, String)$ void
            +invariant(boolean, String)$ void
        }
    }

    namespace Policies_LSP_Strategy_Decorator_CO2_CO3 {
        class FeeCalculationPolicy {
            <<Interface / Strategy>>
            +policyName() String
            +calculateFee(Patient, Doctor, TimeSlot, AppointmentType) Money
        }
        class StandardConsultationPolicy
        class SeniorCitizenDiscountPolicy
        class InsuranceCoPayPolicy
        class EmergencyPriorityPolicy
        class FeePolicyDecorator { <<Decorator>> }
        class HospitalGstTaxDecorator { <<Decorator>> }
        class PriorityBookingFeeDecorator { <<Decorator>> }

        class SchedulingRule {
            <<Interface>>
            +evaluate(Doctor, TimeSlot) RuleEvaluation
        }
        class WorkingHoursSchedulingRule
        class DoctorAvailabilitySchedulingRule

        class SlotAllocator {
            <<Interface / Role>>
            +findAvailableSlot(Doctor, LocalDate, int, LocalTime, LocalTime) Optional~TimeSlot~
        }
        class EarliestSlotAllocator
        class LatestSlotAllocator
        class BufferedGapSlotAllocator
    }

    namespace Ports_DIP_ISP_CO3 {
        class PatientRepository { <<Interface>> }
        class DoctorRepository { <<Interface>> }
        class DepartmentRepository { <<Interface>> }
        class AppointmentRepository { <<Interface>> }
        class NotificationChannel {
            <<Interface / LSP>>
            +send(Patient, String, String) DeliveryReceipt
        }
        class PaymentGatewayPort { <<Interface>> }
    }

    namespace Services_Patterns_CO3 {
        class AppointmentFactory { <<Factory>> }
        class AppointmentObserver { <<Interface / Observer>> }
        class AuditLogObserver
        class PatientNotificationObserver
        class ScheduleValidationService
        class AppointmentBookingService
        class BillingService
        class HospitalAppointmentFacade { <<Facade>> }
    }

    Doctor *-- Money
    Doctor *-- TimeSlot
    Patient *-- ContactInfo
    Appointment *-- TimeSlot
    Appointment *-- AppointmentState
    ConsultationBill *-- Money

    FeeCalculationPolicy <|.. StandardConsultationPolicy
    FeeCalculationPolicy <|.. SeniorCitizenDiscountPolicy
    FeeCalculationPolicy <|.. InsuranceCoPayPolicy
    FeeCalculationPolicy <|.. EmergencyPriorityPolicy
    FeeCalculationPolicy <|.. FeePolicyDecorator
    FeePolicyDecorator <|-- HospitalGstTaxDecorator
    FeePolicyDecorator <|-- PriorityBookingFeeDecorator
    FeePolicyDecorator o-- FeeCalculationPolicy

    SchedulingRule <|.. WorkingHoursSchedulingRule
    SchedulingRule <|.. DoctorAvailabilitySchedulingRule

    SlotAllocator <|.. EarliestSlotAllocator
    SlotAllocator <|.. LatestSlotAllocator
    SlotAllocator <|.. BufferedGapSlotAllocator
    HospitalAppointmentFacade --> SlotAllocator

    AppointmentObserver <|.. AuditLogObserver
    AppointmentObserver <|.. PatientNotificationObserver
    PatientNotificationObserver --> NotificationChannel

    HospitalAppointmentFacade --> AppointmentBookingService
    HospitalAppointmentFacade --> BillingService
    AppointmentBookingService --> ScheduleValidationService
    AppointmentBookingService --> AppointmentFactory
    AppointmentBookingService o-- AppointmentObserver
    AppointmentBookingService --> PatientRepository
    AppointmentBookingService --> DoctorRepository
    AppointmentBookingService --> AppointmentRepository
    ScheduleValidationService --> SchedulingRule
    BillingService --> FeeCalculationPolicy
    BillingService --> PaymentGatewayPort
```

---

## 2. How Each CO Maps to This Single Project

| Course Outcome | Syllabus Topics | Implementation in This Project |
|---|---|---|
| **CO1** | P01: Classes, objects, constructors, domain entities<br>P02: Encapsulation, immutable `Money`, typed IDs<br>Project: Domain model & UML class diagram | `com.hospital.domain.value.*` (`Money`, `PatientId`, `DoctorId`, `DepartmentId`, `AppointmentId`, `BillId`, `TimeSlot`, `ContactInfo`), `com.hospital.domain.entity.*` (`Department`, `Patient`, `Doctor`, `Appointment`, `ConsultationBill`), defensive copies & `docs/UML_Class_Diagram.md` |
| **CO2** | P03: Preconditions, postconditions, method contracts<br>P04: Interfaces, polymorphism, LSP<br>Project: Implement & test behavioural contracts | `com.hospital.contract.*` (`Contracts`, `PreconditionException`, `PostconditionException`, `InvariantException`), DbC checks in all entities & services, LSP interfaces `SlotAllocator` (3 implementations), `FeeCalculationPolicy`, `SchedulingRule`, `NotificationChannel` verified with shared suites & saboteurs in `BehaviouralContractAndLspTest` |
| **CO3** | P05: Coupling, cohesion, Dependency Inversion<br>P06: God Class refactoring & design patterns<br>Project: Implement & demonstrate SOLID & patterns | Before-baseline `MonolithicHospitalManager` refactored into ISP/DIP `com.hospital.port.*` (`@RoleContract`) + `com.hospital.adapter.*`, cohesive SRP services (`ScheduleValidationService`, `AppointmentBookingService`, `BillingService`), Strategy lambdas, observable Decorators (`HospitalGstTaxDecorator`, `PriorityBookingFeeDecorator`), Factory, failure-isolated Observer, Adapter, Facade, and reflection architectural checks in `SolidAndPatternsTest` |
