package com.hospital;

import com.hospital.adapter.CardPaymentGatewayAdapter;
import com.hospital.adapter.EmailNotificationChannel;
import com.hospital.adapter.InMemoryAppointmentRepository;
import com.hospital.adapter.InMemoryDepartmentRepository;
import com.hospital.adapter.InMemoryDoctorRepository;
import com.hospital.adapter.InMemoryPatientRepository;
import com.hospital.adapter.SmsNotificationChannel;
import com.hospital.domain.entity.Appointment;
import com.hospital.domain.entity.AppointmentType;
import com.hospital.domain.entity.ConsultationBill;
import com.hospital.domain.entity.Department;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.entity.Specialization;
import com.hospital.domain.value.AppointmentId;
import com.hospital.domain.value.ContactInfo;
import com.hospital.domain.value.DepartmentId;
import com.hospital.domain.value.DoctorId;
import com.hospital.domain.value.Money;
import com.hospital.domain.value.PatientId;
import com.hospital.domain.value.TimeSlot;
import com.hospital.facade.HospitalAppointmentFacade;
import com.hospital.pattern.decorator.HospitalGstTaxDecorator;
import com.hospital.pattern.factory.AppointmentFactory;
import com.hospital.pattern.observer.AuditLogObserver;
import com.hospital.pattern.observer.PatientNotificationObserver;
import com.hospital.policy.BufferedGapSlotAllocator;
import com.hospital.policy.DoctorAvailabilitySchedulingRule;
import com.hospital.policy.EarliestSlotAllocator;
import com.hospital.policy.EmergencyPriorityPolicy;
import com.hospital.policy.FeeCalculationPolicy;
import com.hospital.policy.InsuranceCoPayPolicy;
import com.hospital.policy.LatestSlotAllocator;
import com.hospital.policy.SeniorCitizenDiscountPolicy;
import com.hospital.policy.SlotAllocator;
import com.hospital.policy.StandardConsultationPolicy;
import com.hospital.policy.WorkingHoursSchedulingRule;
import com.hospital.service.AppointmentBookingService;
import com.hospital.service.BillingService;
import com.hospital.service.ScheduleValidationService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

/**
 * Interactive menu-driven CLI application for the unified Hospital Appointment Management System.
 */
public class HospitalAppointmentApp {

    private final Scanner scanner;
    private final HospitalAppointmentFacade facade;
    private final EmailNotificationChannel emailChannel;
    private final SmsNotificationChannel smsChannel;
    private final AuditLogObserver auditObserver;
    private final List<ConsultationBill> issuedBills = new ArrayList<>();

    public HospitalAppointmentApp(Scanner scanner) {
        this.scanner = scanner;
        var departmentRepo = new InMemoryDepartmentRepository();
        var doctorRepo = new InMemoryDoctorRepository();
        var patientRepo = new InMemoryPatientRepository();
        var appointmentRepo = new InMemoryAppointmentRepository();
        this.emailChannel = new EmailNotificationChannel();
        this.smsChannel = new SmsNotificationChannel();
        this.auditObserver = new AuditLogObserver();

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
        var billingService = new BillingService(new CardPaymentGatewayAdapter());
        this.facade = new HospitalAppointmentFacade(
                departmentRepo, doctorRepo, patientRepo, appointmentRepo, bookingService, billingService);

        seedSampleData();
    }

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            new HospitalAppointmentApp(scanner).runMenuLoop();
        }
    }

    private void seedSampleData() {
        Department cardiology = new Department(DepartmentId.of("DEPT-CAR"), "Cardiology", 3);
        Department orthopedics = new Department(DepartmentId.of("DEPT-ORT"), "Orthopedics", 2);
        Department pediatrics = new Department(DepartmentId.of("DEPT-PED"), "Pediatrics", 1);

        facade.registerDepartment(cardiology);
        facade.registerDepartment(orthopedics);
        facade.registerDepartment(pediatrics);

        facade.registerDoctor(new Doctor(
                DoctorId.of("DOC-1001"), "Dr. Meera Nair", Specialization.CARDIOLOGY,
                cardiology.getId(), Money.inr(1000)));
        facade.registerDoctor(new Doctor(
                DoctorId.of("DOC-1002"), "Dr. Vikram Shetty", Specialization.ORTHOPEDICS,
                orthopedics.getId(), Money.inr(800)));
        facade.registerDoctor(new Doctor(
                DoctorId.of("DOC-1003"), "Dr. Asha Verma", Specialization.PEDIATRICS,
                pediatrics.getId(), Money.inr(600)));

        facade.registerPatient(new Patient(
                PatientId.of("PAT-2001"), "Ramesh Kulkarni", LocalDate.of(1958, 4, 12), "O+",
                new ContactInfo("+919876543210", "ramesh.k@example.com", "MG Road, Bengaluru"),
                true, List.of("Penicillin")));
        facade.registerPatient(new Patient(
                PatientId.of("PAT-2002"), "Ananya Sen", LocalDate.of(1996, 9, 20), "B+",
                new ContactInfo("+919811223344", "ananya.s@example.com", "Indiranagar, Bengaluru"),
                false, List.of()));
    }

    private void runMenuLoop() {
        boolean running = true;
        while (running) {
            printMenu();
            System.out.print("Enter your choice: ");
            System.out.flush();
            if (!scanner.hasNextLine()) {
                break;
            }
            String choice = scanner.nextLine().trim();
            System.out.println();
            try {
                switch (choice) {
                    case "1" -> viewDirectory();
                    case "2" -> registerDepartment();
                    case "3" -> registerDoctor();
                    case "4" -> registerPatient();
                    case "5" -> bookAndBillAppointment();
                    case "6" -> viewAppointmentsAndBills();
                    case "7" -> rescheduleAppointment();
                    case "8" -> completeAppointment();
                    case "9" -> cancelAppointment();
                    case "10" -> viewNotificationsAndAudit();
                    case "11" -> checkDoctorAvailability();
                    case "12" -> HospitalManagementDemo.main(new String[0]);
                    case "0" -> {
                        running = false;
                        System.out.println("Exiting Hospital Appointment Management System. Goodbye!");
                    }
                    default -> System.out.println("Invalid choice. Please enter a number from 0 to 12.");
                }
            } catch (RuntimeException ex) {
                System.out.println("[ERROR] " + ex.getMessage());
            }
        }
    }

    private void printMenu() {
        System.out.println("\n================================================================");
        System.out.println("             HOSPITAL APPOINTMENT MANAGEMENT SYSTEM");
        System.out.println("================================================================");
        System.out.println("  1. View Departments, Doctors & Patients (pre-loaded + new)");
        System.out.println("  2. Register New Department");
        System.out.println("  3. Register New Doctor");
        System.out.println("  4. Register New Patient");
        System.out.println("  5. Book & Bill Appointment (Factory + Strategy + Decorator)");
        System.out.println("  6. View All Appointments & Consultation Bills");
        System.out.println("  7. Reschedule Appointment");
        System.out.println("  8. Complete Appointment (Add Clinical Notes)");
        System.out.println("  9. Cancel Appointment (Release Doctor Slot)");
        System.out.println(" 10. View Dispatched Notifications & Audit Log (Observer)");
        System.out.println(" 11. Check Doctor Availability (SlotAllocator Strategies)");
        System.out.println(" 12. Run Automated Demo (Before vs After God Class Comparison)");
        System.out.println("  0. Exit");
        System.out.println("================================================================");
    }

    private void viewDirectory() {
        System.out.println("--- Departments ---");
        facade.listDepartments().forEach(System.out::println);

        System.out.println("\n--- Doctors ---");
        for (Doctor d : facade.listDoctors()) {
            System.out.println(d + " | ReservedSlots=" + d.getReservedSlots());
        }

        System.out.println("\n--- Patients ---");
        for (Patient p : facade.listPatients()) {
            System.out.println(p + " | Allergies=" + p.getAllergies());
        }
    }

    private void registerDepartment() {
        String id = prompt("Department ID (e.g., DEPT-NEU)");
        String name = prompt("Department Name (e.g., Neurology)");
        int floor = Integer.parseInt(prompt("Floor Number (0-30)"));

        Department dept = new Department(DepartmentId.of(id), name, floor);
        facade.registerDepartment(dept);
        System.out.println("Registered: " + dept);
    }

    private void registerDoctor() {
        viewDepartmentsSummary();
        String id = prompt("Doctor ID (e.g., DOC-1004)");
        String name = prompt("Doctor Full Name (e.g., Dr. Rohan Bose)");
        System.out.println("Preset Specializations: " + Specialization.standardValues()
                + " (or type any new one, e.g., Dentist)");
        Specialization spec = Specialization.of(prompt("Specialization"));
        DepartmentId deptId = DepartmentId.of(prompt("Department ID (e.g., DEPT-CAR)"));
        boolean deptExists = facade.listDepartments().stream().anyMatch(d -> d.getId().equals(deptId));
        if (!deptExists) {
            throw new IllegalArgumentException("Department not registered yet: " + deptId);
        }
        String fee = prompt("Base Consultation Fee in INR (e.g., 900)");

        Doctor doctor = new Doctor(
                DoctorId.of(id), name, spec, deptId, Money.inr(fee));
        facade.registerDoctor(doctor);
        System.out.println("Registered: " + doctor);
    }

    private void registerPatient() {
        String id = prompt("Patient ID (e.g., PAT-2003)");
        String name = prompt("Patient Full Name");
        LocalDate dob = LocalDate.parse(prompt("Date of Birth (YYYY-MM-DD, e.g., 1995-07-15)"));
        String blood = prompt("Blood Group (A+, A-, B+, B-, AB+, AB-, O+, O-)");
        String phone = prompt("Phone Number (e.g., +919876543210)");
        String email = prompt("Email Address");
        String address = prompt("City / Address");
        boolean insured = prompt("Has Insurance? (yes/no)").equalsIgnoreCase("yes");
        String allergiesRaw = prompt("Allergies (comma-separated, or leave blank)");

        List<String> allergies = allergiesRaw.isBlank()
                ? List.of()
                : Arrays.stream(allergiesRaw.split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .toList();

        Patient patient = new Patient(
                PatientId.of(id), name, dob, blood,
                new ContactInfo(phone, email, address), insured, allergies);
        facade.registerPatient(patient);
        System.out.println("Registered: " + patient);
    }

    private void bookAndBillAppointment() {
        viewDirectory();
        String patientId = prompt("\nPatient ID (e.g., PAT-2001)");
        String doctorId = prompt("Doctor ID (e.g., DOC-1001)");

        System.out.println("Appointment Types: 1=STANDARD (30m), 2=FOLLOW_UP (15m), 3=EMERGENCY (45m)");
        AppointmentType type = switch (prompt("Choose Appointment Type (1-3)")) {
            case "2" -> AppointmentType.FOLLOW_UP;
            case "3" -> AppointmentType.EMERGENCY;
            default -> AppointmentType.STANDARD;
        };

        LocalDate defaultTomorrow = LocalDate.now().plusDays(1);
        String dateInput = prompt("Appointment Date (YYYY-MM-DD, press Enter for " + defaultTomorrow + ")");
        LocalDate date = dateInput.isBlank() ? defaultTomorrow : LocalDate.parse(dateInput);
        LocalTime startTime = LocalTime.parse(prompt("Start Time in 24h (HH:MM, OPD 08:00-20:00, e.g., 10:00)"));
        String reason = prompt("Reason for Visit");

        System.out.println("Fee Policy: 1=Standard, 2=Senior Citizen (25% off if age>=60), 3=Insurance Co-Pay (30%), 4=Emergency (150%)");
        FeeCalculationPolicy basePolicy = switch (prompt("Choose Fee Policy (1-4)")) {
            case "2" -> new SeniorCitizenDiscountPolicy();
            case "3" -> new InsuranceCoPayPolicy();
            case "4" -> new EmergencyPriorityPolicy();
            default -> new StandardConsultationPolicy();
        };

        FeeCalculationPolicy finalPolicy = prompt("Apply 5% Hospital GST Decorator? (yes/no)").equalsIgnoreCase("yes")
                ? new HospitalGstTaxDecorator(basePolicy, new BigDecimal("5"))
                : basePolicy;

        String cardToken = prompt("Payment Card Token (min 4 chars, e.g., TOK-1234)");

        var confirmation = facade.bookAndBillAppointment(
                PatientId.of(patientId),
                DoctorId.of(doctorId),
                type,
                date,
                startTime,
                reason,
                finalPolicy,
                cardToken
        );
        issuedBills.add(confirmation.bill());

        System.out.println("\nAppointment Confirmed: " + confirmation.appointment());
        System.out.println("Consultation Bill    : " + confirmation.bill());
    }

    private void viewAppointmentsAndBills() {
        System.out.println("--- Appointments ---");
        List<Appointment> appointments = facade.listAppointments();
        if (appointments.isEmpty()) {
            System.out.println("(No appointments booked yet)");
        } else {
            appointments.forEach(System.out::println);
        }

        System.out.println("\n--- Issued Bills ---");
        if (issuedBills.isEmpty()) {
            System.out.println("(No bills issued yet)");
        } else {
            issuedBills.forEach(System.out::println);
        }
    }

    private void rescheduleAppointment() {
        viewAppointmentsAndBills();
        String apptId = prompt("\nAppointment ID to reschedule (e.g., APT-1001)");
        LocalDate newDate = LocalDate.parse(prompt("New Date (YYYY-MM-DD)"));
        LocalTime newStart = LocalTime.parse(prompt("New Start Time (HH:MM)"));
        LocalTime newEnd = LocalTime.parse(prompt("New End Time (HH:MM)"));

        Appointment updated = facade.rescheduleAppointment(
                AppointmentId.of(apptId), new TimeSlot(newDate, newStart, newEnd));
        System.out.println("Rescheduled: " + updated);
    }

    private void completeAppointment() {
        viewAppointmentsAndBills();
        String apptId = prompt("\nAppointment ID to complete (e.g., APT-1001)");
        String notes = prompt("Clinical Notes");
        facade.completeAppointment(AppointmentId.of(apptId), notes);
        System.out.println("Appointment " + apptId.toUpperCase() + " marked COMPLETED.");
    }

    private void cancelAppointment() {
        viewAppointmentsAndBills();
        String apptId = prompt("\nAppointment ID to cancel (e.g., APT-1001)");
        String reason = prompt("Cancellation Reason");
        facade.cancelAppointment(AppointmentId.of(apptId), reason);
        System.out.println("Appointment " + apptId.toUpperCase() + " cancelled and doctor slot released.");
    }

    private void viewNotificationsAndAudit() {
        System.out.println("--- Email Notifications ---");
        if (emailChannel.getSentReceipts().isEmpty()) {
            System.out.println("(None sent yet)");
        } else {
            emailChannel.getSentReceipts().forEach(System.out::println);
        }

        System.out.println("\n--- SMS Notifications ---");
        if (smsChannel.getSentReceipts().isEmpty()) {
            System.out.println("(None sent yet)");
        } else {
            smsChannel.getSentReceipts().forEach(System.out::println);
        }

        System.out.println("\n--- Audit Trail ---");
        if (auditObserver.getEntries().isEmpty()) {
            System.out.println("(No audit events yet)");
        } else {
            auditObserver.getEntries().forEach(System.out::println);
        }
    }

    private void viewDepartmentsSummary() {
        System.out.println("Registered Departments:");
        facade.listDepartments().forEach(d -> System.out.println("  " + d.getId() + " -> " + d.getName()));
    }

    private void checkDoctorAvailability() {
        System.out.println("--- Doctors ---");
        facade.listDoctors().forEach(d -> System.out.println("  " + d.getId() + " | " + d.getFullName()
                + " | Reserved=" + d.getReservedSlots()));
        String doctorId = prompt("\nDoctor ID (e.g., DOC-1001)");
        LocalDate defaultTomorrow = LocalDate.now().plusDays(1);
        String dateInput = prompt("Date (YYYY-MM-DD, Enter for " + defaultTomorrow + ")");
        LocalDate date = dateInput.isBlank() ? defaultTomorrow : LocalDate.parse(dateInput);
        int duration = Integer.parseInt(prompt("Slot duration in minutes (15-120, e.g., 30)"));
        LocalTime start = LocalTime.parse(prompt("Search start (HH:MM, >= 08:00, e.g., 09:00)"));
        LocalTime end = LocalTime.parse(prompt("Search end (HH:MM, <= 20:00, e.g., 17:00)"));

        System.out.println("Allocator: 1=EarliestSlot, 2=LatestSlot, 3=BufferedGapPreferred");
        SlotAllocator allocator = switch (prompt("Choose SlotAllocator (1-3)")) {
            case "2" -> new LatestSlotAllocator();
            case "3" -> new BufferedGapSlotAllocator();
            default -> new EarliestSlotAllocator();
        };

        var slot = facade.findAvailableSlot(DoctorId.of(doctorId), date, duration, start, end, allocator);
        System.out.println(slot.map(s -> "Suggested Slot (" + allocator.allocatorName() + "): " + s)
                .orElse("No free slot found in [" + start + " - " + end + "] on " + date));
    }

    private String prompt(String label) {
        System.out.print(label + ": ");
        System.out.flush();
        if (!scanner.hasNextLine()) {
            throw new IllegalStateException("Input stream closed.");
        }
        return scanner.nextLine().trim();
    }
}
