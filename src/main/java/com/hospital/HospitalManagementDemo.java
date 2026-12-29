package com.hospital;

import com.hospital.adapter.CardPaymentGatewayAdapter;
import com.hospital.adapter.EmailNotificationChannel;
import com.hospital.adapter.InMemoryAppointmentRepository;
import com.hospital.adapter.InMemoryDepartmentRepository;
import com.hospital.adapter.InMemoryDoctorRepository;
import com.hospital.adapter.InMemoryPatientRepository;
import com.hospital.adapter.SmsNotificationChannel;
import com.hospital.domain.entity.AppointmentType;
import com.hospital.domain.entity.Department;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.entity.Specialization;
import com.hospital.domain.value.ContactInfo;
import com.hospital.domain.value.DepartmentId;
import com.hospital.domain.value.DoctorId;
import com.hospital.domain.value.Money;
import com.hospital.domain.value.PatientId;
import com.hospital.domain.value.TimeSlot;
import com.hospital.facade.HospitalAppointmentFacade;
import com.hospital.legacy.MonolithicHospitalManager;
import com.hospital.pattern.decorator.HospitalGstTaxDecorator;
import com.hospital.pattern.factory.AppointmentFactory;
import com.hospital.pattern.observer.AuditLogObserver;
import com.hospital.pattern.observer.PatientNotificationObserver;
import com.hospital.policy.DoctorAvailabilitySchedulingRule;
import com.hospital.policy.EmergencyPriorityPolicy;
import com.hospital.policy.FeeCalculationPolicy;
import com.hospital.policy.InsuranceCoPayPolicy;
import com.hospital.policy.SeniorCitizenDiscountPolicy;
import com.hospital.policy.WorkingHoursSchedulingRule;
import com.hospital.service.AppointmentBookingService;
import com.hospital.service.BillingService;
import com.hospital.service.ScheduleValidationService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * End-to-end demonstration of the unified Hospital Appointment Management System
 * integrating CO1 (Domain Model, Encapsulation, Immutable Money, Typed IDs),
 * CO2 (Design-by-Contract, Interfaces, Polymorphism, LSP), and
 * CO3 (Coupling/Cohesion, DIP, God Class Refactoring, SOLID & Design Patterns).
 */
public class HospitalManagementDemo {

    public static void main(String[] args) {
        System.out.println("=== Hospital Appointment Management System (Unified CO1-CO3) ===\n");

        // Legacy God Class baseline (CO3 P06 comparison)
        MonolithicHospitalManager legacy = new MonolithicHospitalManager();
        legacy.registerPatient("PAT-001", "Legacy Patient", "legacy@example.com");
        legacy.registerDoctor("DOC-001", "Dr. Legacy", new BigDecimal("1000"));
        legacy.bookAndChargeAndNotify(
                "APT-001", "PAT-001", "DOC-001",
                LocalDate.now().plusDays(1), "10:00", "INSURANCE", "CARD-9999");
        System.out.println("[Before Refactoring - God Class] Invoices: " + legacy.getInvoices());

        // Composition Root: wire DIP Ports to Adapters
        var departmentRepo = new InMemoryDepartmentRepository();
        var doctorRepo = new InMemoryDoctorRepository();
        var patientRepo = new InMemoryPatientRepository();
        var appointmentRepo = new InMemoryAppointmentRepository();
        var emailChannel = new EmailNotificationChannel();
        var smsChannel = new SmsNotificationChannel();
        var paymentGateway = new CardPaymentGatewayAdapter();
        var auditObserver = new AuditLogObserver();

        var scheduleValidation = new ScheduleValidationService(
                appointmentRepo,
                List.of(new WorkingHoursSchedulingRule(), new DoctorAvailabilitySchedulingRule())
        );
        var bookingService = new AppointmentBookingService(
                patientRepo,
                doctorRepo,
                appointmentRepo,
                scheduleValidation,
                new AppointmentFactory(),
                List.of(
                        auditObserver,
                        new PatientNotificationObserver(emailChannel),
                        new PatientNotificationObserver(smsChannel)
                )
        );
        var billingService = new BillingService(paymentGateway);
        var hospital = new HospitalAppointmentFacade(
                departmentRepo, doctorRepo, patientRepo, appointmentRepo, bookingService, billingService);

        // CO1 Domain Entities & Typed IDs
        Department cardiology = new Department(DepartmentId.of("DEPT-CAR"), "Cardiology", 3);
        Doctor drMeera = new Doctor(
                DoctorId.of("DOC-1001"),
                "Dr. Meera Nair",
                Specialization.CARDIOLOGY,
                cardiology.getId(),
                Money.inr(1000)
        );
        Patient seniorInsured = new Patient(
                PatientId.of("PAT-2001"),
                "Ramesh Kulkarni",
                LocalDate.of(1958, 4, 12),
                "O+",
                new ContactInfo("+919876543210", "ramesh.k@example.com", "MG Road, Bengaluru"),
                true,
                List.of("Penicillin")
        );
        Patient emergencyWalkIn = new Patient(
                PatientId.of("PAT-2002"),
                "Ananya Sen",
                LocalDate.of(1996, 9, 20),
                "B+",
                new ContactInfo("+919811223344", "ananya.s@example.com", "Indiranagar, Bengaluru"),
                false,
                List.of()
        );

        hospital.registerDepartment(cardiology);
        hospital.registerDoctor(drMeera);
        hospital.registerPatient(seniorInsured);
        hospital.registerPatient(emergencyWalkIn);

        LocalDate tomorrow = LocalDate.now().plusDays(1);

        // CO2 + CO3 Strategy + Decorator: Insurance Co-Pay (30% = INR 300) + 5% GST = INR 315.00
        FeeCalculationPolicy insuredWithGst =
                new HospitalGstTaxDecorator(new InsuranceCoPayPolicy(), new BigDecimal("5"));
        var c1 = hospital.bookAndBillAppointment(
                seniorInsured.getId(), drMeera.getId(), AppointmentType.STANDARD,
                tomorrow, LocalTime.of(9, 0), "Annual cardiac review",
                insuredWithGst, "TOK-CARD-1111");

        // Senior Citizen Policy (25% off = INR 750.00) on follow-up
        var c2 = hospital.bookAndBillAppointment(
                seniorInsured.getId(), drMeera.getId(), AppointmentType.FOLLOW_UP,
                tomorrow, LocalTime.of(10, 0), "ECG follow-up",
                new SeniorCitizenDiscountPolicy(), "TOK-CARD-2222");

        // Emergency Priority (150% = INR 1500) + 5% GST = INR 1575.00
        FeeCalculationPolicy emergencyWithGst =
                new HospitalGstTaxDecorator(new EmergencyPriorityPolicy(), new BigDecimal("5"));
        var c3 = hospital.bookAndBillAppointment(
                emergencyWalkIn.getId(), drMeera.getId(), AppointmentType.EMERGENCY,
                tomorrow, LocalTime.of(11, 0), "Acute chest discomfort",
                emergencyWithGst, "TOK-CARD-3333");

        // Lifecycle transitions with DbC verification
        hospital.rescheduleAppointment(c2.appointment().getId(),
                new TimeSlot(tomorrow, LocalTime.of(10, 30), LocalTime.of(10, 45)));
        hospital.completeAppointment(c1.appointment().getId(), "Vitals normal, ECG stable.");

        System.out.println("\n[After Refactoring - Unified SOLID Architecture]");
        System.out.println("Department       : " + cardiology);
        System.out.println("Booking #1 Bill  : " + c1.bill());
        System.out.println("Booking #2 Bill  : " + c2.bill());
        System.out.println("Booking #3 Bill  : " + c3.bill());

        System.out.println("\nDispatched Email Notifications:");
        emailChannel.getSentReceipts().forEach(System.out::println);

        System.out.println("\nAudit Log Events:");
        auditObserver.getEntries().forEach(System.out::println);
    }
}
