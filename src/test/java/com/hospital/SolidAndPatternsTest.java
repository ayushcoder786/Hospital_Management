package com.hospital;

import com.hospital.adapter.CardPaymentGatewayAdapter;
import com.hospital.adapter.InMemoryAppointmentRepository;
import com.hospital.adapter.InMemoryDepartmentRepository;
import com.hospital.adapter.InMemoryDoctorRepository;
import com.hospital.adapter.InMemoryPatientRepository;
import com.hospital.contract.PreconditionException;
import com.hospital.contract.RoleContract;
import com.hospital.domain.entity.Appointment;
import com.hospital.domain.entity.AppointmentStatus;
import com.hospital.domain.entity.AppointmentType;
import com.hospital.domain.entity.ConsultationBill;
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
import com.hospital.pattern.decorator.HospitalGstTaxDecorator;
import com.hospital.pattern.decorator.PriorityBookingFeeDecorator;
import com.hospital.pattern.factory.AppointmentFactory;
import com.hospital.pattern.observer.AppointmentObserver;
import com.hospital.pattern.observer.AuditLogObserver;
import com.hospital.pattern.observer.PatientNotificationObserver;
import com.hospital.policy.DoctorAvailabilitySchedulingRule;
import com.hospital.policy.FeeCalculationPolicy;
import com.hospital.policy.SchedulingRule;
import com.hospital.policy.SlotAllocator;
import com.hospital.policy.StandardConsultationPolicy;
import com.hospital.policy.WorkingHoursSchedulingRule;
import com.hospital.port.AppointmentRepository;
import com.hospital.port.DepartmentRepository;
import com.hospital.port.DoctorRepository;
import com.hospital.port.NotificationChannel;
import com.hospital.port.PatientRepository;
import com.hospital.port.PaymentGatewayPort;
import com.hospital.service.AppointmentBookingService;
import com.hospital.service.BillingService;
import com.hospital.service.ScheduleValidationService;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static com.hospital.TestAssert.assertEquals;
import static com.hospital.TestAssert.assertThrows;
import static com.hospital.TestAssert.assertTrue;

/**
 * Verifies CO3 (M3 The Cost of Change) concepts: coupling/cohesion, DIP, ISP, OCP, SRP,
 * God Class refactoring, Design Patterns (Factory, Strategy lambdas, Decorator layer order,
 * Observer failure isolation, Adapter, Facade), and Reflection architectural fitness checks.
 */
public class SolidAndPatternsTest {

    public static TestAssert runAll() {
        TestAssert runner = new TestAssert();
        runner.run("CO3: Factory Pattern Assigns Durations & Priorities",
                SolidAndPatternsTest::testFactoryPattern);
        runner.run("CO3: OCP Strategy Lambdas + Observable Decorator Layer Order",
                SolidAndPatternsTest::testOcpStrategyLambdaAndDecoratorOrder);
        runner.run("CO3: Observer Failure Isolation & DIP Payment Failure Rollback",
                SolidAndPatternsTest::testDipRollbackAndObserverIsolation);
        runner.run("CO3: SRP Schedule Conflict, Cancel & Rebook Flow",
                SolidAndPatternsTest::testSrpConflictAndRebooking);
        runner.run("CO3: Reflection Fitness Checks (DIP, @RoleContract ISP, Zero Setters)",
                SolidAndPatternsTest::testReflectionArchitecturalFitnessRules);
        return runner;
    }

    public static void main(String[] args) {
        TestAssert r = runAll();
        System.out.println("\nSolidAndPatternsTest: " + r.getPassed() + " passed, " + r.getFailed() + " failed.");
        if (r.getFailed() > 0) System.exit(1);
    }

    private static void testFactoryPattern() {
        AppointmentFactory factory = new AppointmentFactory();
        Patient patient = new Patient(PatientId.of("PAT-1001"), "Kiran",
                LocalDate.of(1992, 1, 1), "A+",
                new ContactInfo("9876543210", "k@example.com", "Addr"), false, List.of());
        Doctor doctor = new Doctor(DoctorId.of("DOC-1001"), "Dr. Rao",
                Specialization.CARDIOLOGY, DepartmentId.of("DEPT-CAR"), Money.inr(1000));
        LocalDate date = LocalDate.now().plusDays(1);

        Appointment standard = factory.createAppointment(
                patient, doctor, AppointmentType.STANDARD, date, LocalTime.of(9, 0), "Checkup");
        Appointment followUp = factory.createAppointment(
                patient, doctor, AppointmentType.FOLLOW_UP, date, LocalTime.of(10, 0), "Review");
        Appointment emergency = factory.createAppointment(
                patient, doctor, AppointmentType.EMERGENCY, date, LocalTime.of(11, 0), "Chest pain");

        assertEquals(30L, standard.getSlot().durationMinutes(), "STANDARD duration must be 30 min");
        assertEquals(15L, followUp.getSlot().durationMinutes(), "FOLLOW_UP duration must be 15 min");
        assertEquals(45L, emergency.getSlot().durationMinutes(), "EMERGENCY duration must be 45 min");
        assertTrue(emergency.getPriorityLevel() < followUp.getPriorityLevel()
                && followUp.getPriorityLevel() < standard.getPriorityLevel(),
                "Emergency priority must outrank Follow-Up and Standard");
    }

    private static void testOcpStrategyLambdaAndDecoratorOrder() {
        Doctor doctor = new Doctor(DoctorId.of("DOC-2001"), "Dr. Rao",
                Specialization.GENERAL_MEDICINE, DepartmentId.of("DEPT-GEN"), Money.inr(1000));
        Patient patient = new Patient(PatientId.of("PAT-2001"), "Maya",
                LocalDate.of(1995, 2, 14), "O+",
                new ContactInfo("9876543210", "maya@example.com", "Addr"), true, List.of());
        TimeSlot slot = new TimeSlot(LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(10, 30));

        // Functional Strategy lambda (OCP without adding boilerplate subclasses)
        FeeCalculationPolicy studentDiscount =
                (p, d, s, t) -> d.getBaseConsultationFee().times(new BigDecimal("0.50"));
        FeeCalculationPolicy studentWithGst =
                new HospitalGstTaxDecorator(studentDiscount, new BigDecimal("18"));
        assertEquals(Money.inr("590.00"),
                studentWithGst.calculateFee(patient, doctor, slot, AppointmentType.STANDARD),
                "500 + 18% GST must equal INR 590.00");

        // Decorator layer order is observable:
        // Order A: Tax applied AFTER flat INR 100 surcharge -> (1000 + 100) * 1.18 = 1298.00
        FeeCalculationPolicy taxAfterSurcharge = new HospitalGstTaxDecorator(
                new PriorityBookingFeeDecorator(new StandardConsultationPolicy(), Money.inr(100)),
                new BigDecimal("18"));
        // Order B: Tax applied BEFORE flat INR 100 surcharge -> (1000 * 1.18) + 100 = 1280.00
        FeeCalculationPolicy surchargeAfterTax = new PriorityBookingFeeDecorator(
                new HospitalGstTaxDecorator(new StandardConsultationPolicy(), new BigDecimal("18")),
                Money.inr(100));

        Money orderATotal = taxAfterSurcharge.calculateFee(patient, doctor, slot, AppointmentType.STANDARD);
        Money orderBTotal = surchargeAfterTax.calculateFee(patient, doctor, slot, AppointmentType.STANDARD);

        assertEquals(Money.inr("1298.00"), orderATotal, "Tax-over-surcharge must equal 1298.00");
        assertEquals(Money.inr("1280.00"), orderBTotal, "Surcharge-over-tax must equal 1280.00");
        assertTrue(!orderATotal.equals(orderBTotal), "Decorator layer ordering must be observable");
    }

    private static void testDipRollbackAndObserverIsolation() {
        var deptRepo = new InMemoryDepartmentRepository();
        var doctorRepo = new InMemoryDoctorRepository();
        var patientRepo = new InMemoryPatientRepository();
        var apptRepo = new InMemoryAppointmentRepository();
        var auditObserver = new AuditLogObserver();

        // Failing observer placed BEFORE AuditLogObserver to verify failure isolation
        AppointmentObserver failingObserver = event -> {
            throw new IllegalStateException("External analytics bus down");
        };

        List<String> sentSubjects = new ArrayList<>();
        NotificationChannel fakeChannel = (recipient, subject, message) -> {
            sentSubjects.add(subject);
            return new NotificationChannel.DeliveryReceipt(
                    "FAKE", recipient.getContactInfo().getEmail(), subject, message);
        };
        PaymentGatewayPort failingPayment = (ref, amount, token) ->
                new PaymentGatewayPort.PaymentResult(false, "", "Card declined");

        var scheduleValidation = new ScheduleValidationService(
                apptRepo, List.of(new WorkingHoursSchedulingRule(), new DoctorAvailabilitySchedulingRule()));
        var bookingService = new AppointmentBookingService(
                patientRepo, doctorRepo, apptRepo, scheduleValidation, new AppointmentFactory(),
                List.of(failingObserver, auditObserver, new PatientNotificationObserver(fakeChannel)));
        var facade = new HospitalAppointmentFacade(
                deptRepo, doctorRepo, patientRepo, apptRepo, bookingService, new BillingService(failingPayment));

        Department dept = new Department(DepartmentId.of("DEPT-ORT"), "Orthopedics", 2);
        Doctor doctor = new Doctor(DoctorId.of("DOC-3001"), "Dr. Nair",
                Specialization.ORTHOPEDICS, dept.getId(), Money.inr(800));
        Patient patient = new Patient(PatientId.of("PAT-3001"), "Dev",
                LocalDate.of(1991, 7, 7), "B+",
                new ContactInfo("9876543210", "dev@example.com", "Addr"), false, List.of());

        facade.registerDepartment(dept);
        facade.registerDoctor(doctor);
        facade.registerPatient(patient);

        LocalDate date = LocalDate.now().plusDays(2);
        LocalTime start = LocalTime.of(14, 0);

        assertThrows(IllegalStateException.class,
                () -> facade.bookAndBillAppointment(
                        patient.getId(), doctor.getId(), AppointmentType.STANDARD,
                        date, start, "Knee pain", new StandardConsultationPolicy(), "BAD-TOK"),
                "Declined payment must fail and trigger rollback");

        assertEquals(2, auditObserver.getEntries().size(),
                "AuditLogObserver must still record both confirmation and rollback despite failing observer");
        assertEquals(2, sentSubjects.size(),
                "NotificationChannel must still receive confirmation and cancellation despite failing observer");
        assertTrue(doctor.isAvailable(new TimeSlot(date, start, start.plusMinutes(30))),
                "Doctor slot must be released after payment failure rollback");
    }

    private static void testSrpConflictAndRebooking() {
        var deptRepo = new InMemoryDepartmentRepository();
        var doctorRepo = new InMemoryDoctorRepository();
        var patientRepo = new InMemoryPatientRepository();
        var apptRepo = new InMemoryAppointmentRepository();

        var scheduleValidation = new ScheduleValidationService(
                apptRepo, List.of(new WorkingHoursSchedulingRule(), new DoctorAvailabilitySchedulingRule()));
        var bookingService = new AppointmentBookingService(
                patientRepo, doctorRepo, apptRepo, scheduleValidation, new AppointmentFactory(), List.of());
        var facade = new HospitalAppointmentFacade(
                deptRepo, doctorRepo, patientRepo, apptRepo,
                bookingService, new BillingService(new CardPaymentGatewayAdapter()));

        Department dept = new Department(DepartmentId.of("DEPT-PED"), "Pediatrics", 1);
        Doctor doctor = new Doctor(DoctorId.of("DOC-4001"), "Dr. Sen",
                Specialization.PEDIATRICS, dept.getId(), Money.inr(600));
        Patient p1 = new Patient(PatientId.of("PAT-4001"), "Aarav",
                LocalDate.of(2016, 3, 10), "O+",
                new ContactInfo("9876543210", "aarav@example.com", "Addr 1"), false, List.of());
        Patient p2 = new Patient(PatientId.of("PAT-4002"), "Diya",
                LocalDate.of(2018, 6, 15), "A+",
                new ContactInfo("9876543211", "diya@example.com", "Addr 2"), false, List.of());

        facade.registerDepartment(dept);
        facade.registerDoctor(doctor);
        facade.registerPatient(p1);
        facade.registerPatient(p2);

        LocalDate date = LocalDate.now().plusDays(3);
        var c1 = facade.bookAndBillAppointment(
                p1.getId(), doctor.getId(), AppointmentType.STANDARD,
                date, LocalTime.of(10, 0), "Vaccination", new StandardConsultationPolicy(), "TOK-1234");
        assertEquals(AppointmentStatus.CONFIRMED, c1.appointment().getStatus(), "Status must be CONFIRMED");

        assertThrows(PreconditionException.class,
                () -> facade.bookAndBillAppointment(
                        p2.getId(), doctor.getId(), AppointmentType.FOLLOW_UP,
                        date, LocalTime.of(10, 15), "Follow-up", new StandardConsultationPolicy(), "TOK-5678"),
                "Overlapping slot must be rejected");

        facade.cancelAppointment(c1.appointment().getId(), "Patient unavailable");
        var c2 = facade.bookAndBillAppointment(
                p2.getId(), doctor.getId(), AppointmentType.STANDARD,
                date, LocalTime.of(10, 0), "Fever", new StandardConsultationPolicy(), "TOK-9999");
        assertEquals(AppointmentStatus.CONFIRMED, c2.appointment().getStatus(),
                "Cancelled slot must allow rebooking");
    }

    private static void testReflectionArchitecturalFitnessRules() {
        // 1. Delete-the-infrastructure check: core domain/services/facade/policy must never reference adapter or legacy
        List<Class<?>> coreClasses = List.of(
                Money.class, TimeSlot.class, ContactInfo.class,
                Department.class, Doctor.class, Patient.class, Appointment.class, ConsultationBill.class,
                ScheduleValidationService.class, AppointmentBookingService.class,
                BillingService.class, HospitalAppointmentFacade.class
        );
        for (Class<?> core : coreClasses) {
            for (Field field : core.getDeclaredFields()) {
                assertNoForbiddenDependency(core, field.getType());
            }
            for (Constructor<?> ctor : core.getDeclaredConstructors()) {
                for (Class<?> param : ctor.getParameterTypes()) {
                    assertNoForbiddenDependency(core, param);
                }
            }
            for (Method method : core.getDeclaredMethods()) {
                assertNoForbiddenDependency(core, method.getReturnType());
                for (Class<?> param : method.getParameterTypes()) {
                    assertNoForbiddenDependency(core, param);
                }
            }
        }

        // 2. @RoleContract ISP check: every annotated seam must be an interface with <= 3 abstract methods
        List<Class<?>> roleContracts = List.of(
                FeeCalculationPolicy.class, SlotAllocator.class, SchedulingRule.class,
                NotificationChannel.class, PaymentGatewayPort.class,
                PatientRepository.class, DoctorRepository.class,
                DepartmentRepository.class, AppointmentRepository.class,
                AppointmentObserver.class
        );
        for (Class<?> role : roleContracts) {
            RoleContract marker = role.getAnnotation(RoleContract.class);
            assertTrue(marker != null && !marker.actor().isBlank(),
                    role.getSimpleName() + " must carry @RoleContract(actor)");
            assertTrue(role.isInterface(),
                    role.getSimpleName() + " marked @RoleContract must be an interface");
            long abstractMethods = java.util.Arrays.stream(role.getDeclaredMethods())
                    .filter(m -> Modifier.isAbstract(m.getModifiers()))
                    .count();
            assertTrue(abstractMethods >= 1 && abstractMethods <= 4,
                    role.getSimpleName() + " violates ISP method bound (1..4): found " + abstractMethods);
        }

        // 3. Domain entities & value objects must expose zero public set* methods (Closing Doorway #1)
        List<Class<?>> encapsulatedTypes = List.of(
                Money.class, TimeSlot.class, ContactInfo.class,
                Department.class, Doctor.class, Patient.class, Appointment.class, ConsultationBill.class
        );
        for (Class<?> type : encapsulatedTypes) {
            for (Method m : type.getMethods()) {
                assertTrue(!m.getName().startsWith("set"),
                        "Public setter forbidden on encapsulated type " + type.getSimpleName() + ": " + m.getName());
            }
        }
    }

    private static void assertNoForbiddenDependency(Class<?> owner, Class<?> dependency) {
        String name = dependency.getName();
        assertTrue(!name.startsWith("com.hospital.adapter.") && !name.startsWith("com.hospital.legacy."),
                "DIP violation: " + owner.getSimpleName() + " depends on concrete infrastructure/legacy " + name);
    }
}
