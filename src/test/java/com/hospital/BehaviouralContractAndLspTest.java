package com.hospital;

import com.hospital.adapter.EmailNotificationChannel;
import com.hospital.adapter.SmsNotificationChannel;
import com.hospital.contract.Contracts;
import com.hospital.contract.InvariantException;
import com.hospital.contract.PostconditionException;
import com.hospital.contract.PreconditionException;
import com.hospital.domain.entity.Appointment;
import com.hospital.domain.entity.AppointmentStatus;
import com.hospital.domain.entity.AppointmentType;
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
import com.hospital.pattern.decorator.HospitalGstTaxDecorator;
import com.hospital.policy.BufferedGapSlotAllocator;
import com.hospital.policy.DoctorAvailabilitySchedulingRule;
import com.hospital.policy.EarliestSlotAllocator;
import com.hospital.policy.EmergencyPriorityPolicy;
import com.hospital.policy.FeeCalculationPolicy;
import com.hospital.policy.InsuranceCoPayPolicy;
import com.hospital.policy.LatestSlotAllocator;
import com.hospital.policy.SchedulingRule;
import com.hospital.policy.SeniorCitizenDiscountPolicy;
import com.hospital.policy.SlotAllocator;
import com.hospital.policy.StandardConsultationPolicy;
import com.hospital.policy.WorkingHoursSchedulingRule;
import com.hospital.port.NotificationChannel;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static com.hospital.TestAssert.assertEquals;
import static com.hospital.TestAssert.assertThrows;
import static com.hospital.TestAssert.assertTrue;

/**
 * Verifies CO2 (M2 Modelling II) concepts: preconditions, postconditions, invariants,
 * contract violation blame (caller vs implementer), role interfaces, shared LSP
 * contract suites across all SlotAllocator / Fee / Notification / Scheduling implementations,
 * and catching intentional Saboteur implementations.
 */
public class BehaviouralContractAndLspTest {

    public static TestAssert runAll() {
        TestAssert runner = new TestAssert();
        runner.run("CO2: Preconditions, Postconditions, Invariants & Blame Messages",
                BehaviouralContractAndLspTest::testBehaviouralContractsAndBlame);
        runner.run("CO2: Shared SlotAllocator Contract Suite (3 Real Implementations)",
                BehaviouralContractAndLspTest::testSlotAllocatorSharedContractSuitePassesAllThree);
        runner.run("CO2: Shared Contract Suites Catch Saboteurs (Side-Effect / Throwing / Empty Override)",
                BehaviouralContractAndLspTest::testSharedSuiteCatchesSaboteurs);
        runner.run("CO2: LSP Substitutability Across All FeeCalculationPolicy Subtypes",
                BehaviouralContractAndLspTest::testLspFeePolicies);
        runner.run("CO2: LSP Substitutability Across All NotificationChannel Subtypes",
                BehaviouralContractAndLspTest::testLspNotificationChannels);
        runner.run("CO2: LSP Substitutability Across All SchedulingRule Subtypes",
                BehaviouralContractAndLspTest::testLspSchedulingRules);
        return runner;
    }

    public static void main(String[] args) {
        TestAssert r = runAll();
        System.out.println("\nBehaviouralContractAndLspTest: " + r.getPassed() + " passed, " + r.getFailed() + " failed.");
        if (r.getFailed() > 0) System.exit(1);
    }

    private static void testBehaviouralContractsAndBlame() {
        // Precondition failure blames caller; Postcondition & Invariant failures blame implementer
        PreconditionException pre = assertAndCapture(PreconditionException.class,
                () -> Contracts.require(false, "Slot duration invalid"));
        assertTrue(pre.getMessage().contains("Caller broke @pre"),
                "Precondition exception must blame caller");

        PostconditionException post = assertAndCapture(PostconditionException.class,
                () -> Contracts.ensure(false, "Returned fee negative"));
        assertTrue(post.getMessage().contains("Implementer broke @post"),
                "Postcondition exception must blame implementer");

        InvariantException inv = assertAndCapture(InvariantException.class,
                () -> Contracts.invariant(false, "Schedule corrupted"));
        assertTrue(inv.getMessage().contains("Implementer broke @invariant"),
                "Invariant exception must blame implementer");

        TimeSlot s1 = new TimeSlot(LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(10, 30));
        TimeSlot s2 = new TimeSlot(LocalDate.now().plusDays(1), LocalTime.of(11, 0), LocalTime.of(11, 30));

        Appointment appt = new Appointment(
                AppointmentId.of("APT-2001"), PatientId.of("PAT-1001"), DoctorId.of("DOC-1001"),
                DepartmentId.of("DEPT-CAR"), AppointmentType.STANDARD, s1, 3, "Checkup");

        assertThrows(PreconditionException.class, () -> appt.complete("Done"),
                "Cannot complete REQUESTED appointment");

        appt.confirm();
        assertThrows(PreconditionException.class, () -> appt.reschedule(s1),
                "Rescheduling to identical slot must fail precondition");

        appt.reschedule(s2);
        assertEquals(s2, appt.getSlot(), "Postcondition: rescheduled slot updated");

        assertThrows(PreconditionException.class, () -> appt.complete("   "),
                "Blank clinical notes must fail precondition");

        appt.complete("Normal ECG");
        assertEquals(AppointmentStatus.COMPLETED, appt.getStatus(), "Postcondition: status is COMPLETED");
    }

    private static void testSlotAllocatorSharedContractSuitePassesAllThree() {
        List<SlotAllocator> implementations = List.of(
                new EarliestSlotAllocator(),
                new LatestSlotAllocator(),
                new BufferedGapSlotAllocator()
        );

        for (SlotAllocator allocator : implementations) {
            verifySlotAllocatorContract(allocator);
        }
    }

    private static void testSharedSuiteCatchesSaboteurs() {
        // Saboteur 1: Finds a real free slot, then secretly violates pure-query side-effect clause
        SlotAllocator mutatingSaboteur = new SlotAllocator() {
            private final SlotAllocator delegate = new EarliestSlotAllocator();

            @Override
            public String allocatorName() {
                return "SaboteurMutatingAllocator";
            }

            @Override
            public Optional<TimeSlot> findAvailableSlot(
                    Doctor doctor, LocalDate date, int durationMinutes, LocalTime windowStart, LocalTime windowEnd) {
                Optional<TimeSlot> slot = delegate.findAvailableSlot(
                        doctor, date, durationMinutes, windowStart, windowEnd);
                slot.ifPresent(doctor::reserveSlot); // Breaks pure-query side-effect clause!
                return slot;
            }
        };
        assertThrows(AssertionError.class, () -> verifySlotAllocatorContract(mutatingSaboteur),
                "Shared SlotAllocator suite must catch side-effect saboteur");

        // Saboteur 2: Violates LSP via Added Precondition / Throwing Override
        FeeCalculationPolicy throwingSaboteur = new FeeCalculationPolicy() {
            @Override
            public String policyName() {
                return "SaboteurAddedPreconditionPolicy";
            }

            @Override
            public Money calculateFee(Patient patient, Doctor doctor, TimeSlot slot, AppointmentType type) {
                if (!patient.isSeniorCitizenOn(slot.getDate())) {
                    throw new UnsupportedOperationException("Only senior citizens accepted!");
                }
                return doctor.getBaseConsultationFee();
            }
        };
        assertThrows(UnsupportedOperationException.class, () -> verifyFeePolicyContract(throwingSaboteur),
                "Shared FeeCalculationPolicy suite must catch throwing/added-precondition saboteur");

        // Saboteur 3: Violates LSP via Empty Override (returns null DeliveryReceipt)
        NotificationChannel emptyOverrideSaboteur = (recipient, subject, message) -> null;
        assertThrows(AssertionError.class, () -> verifyNotificationChannelContract(emptyOverrideSaboteur),
                "Shared NotificationChannel suite must catch empty-override saboteur");
    }

    private static void testLspFeePolicies() {
        List<FeeCalculationPolicy> allPolicies = List.of(
                new StandardConsultationPolicy(),
                new SeniorCitizenDiscountPolicy(),
                new InsuranceCoPayPolicy(),
                new EmergencyPriorityPolicy(),
                new HospitalGstTaxDecorator(new EmergencyPriorityPolicy(), new BigDecimal("18"))
        );

        for (FeeCalculationPolicy policy : allPolicies) {
            verifyFeePolicyContract(policy);
        }
    }

    private static void testLspNotificationChannels() {
        List<NotificationChannel> channels = List.of(
                new EmailNotificationChannel(),
                new SmsNotificationChannel()
        );
        for (NotificationChannel channel : channels) {
            verifyNotificationChannelContract(channel);
        }
    }

    private static void testLspSchedulingRules() {
        List<SchedulingRule> rules = List.of(
                new WorkingHoursSchedulingRule(),
                new DoctorAvailabilitySchedulingRule()
        );
        Doctor doctor = new Doctor(DoctorId.of("DOC-8020"), "Dr. Bose",
                Specialization.PEDIATRICS, DepartmentId.of("DEPT-PED"), Money.inr(600));
        TimeSlot validSlot = new TimeSlot(LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(10, 30));
        TimeSlot afterHours = new TimeSlot(LocalDate.now().plusDays(1), LocalTime.of(22, 0), LocalTime.of(22, 30));

        for (SchedulingRule rule : rules) {
            for (TimeSlot candidate : List.of(validSlot, afterHours)) {
                SchedulingRule.RuleEvaluation eval = rule.evaluate(doctor, candidate);
                assertTrue(eval != null, "Rule evaluation must not be null");
                assertTrue(eval.getReason() != null && !eval.getReason().isBlank(),
                        "Evaluation reason must not be blank");
            }
        }
    }

    // --- Shared Contract Suites (one suite judges every implementation identically) ---

    private static void verifySlotAllocatorContract(SlotAllocator allocator) {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalTime start = LocalTime.of(9, 0);
        LocalTime end = LocalTime.of(11, 0);

        Doctor doctor = new Doctor(DoctorId.of("DOC-9001"), "Dr. Test",
                Specialization.GENERAL_MEDICINE, DepartmentId.of("DEPT-GEN"), Money.inr(500));
        doctor.reserveSlot(new TimeSlot(date, LocalTime.of(9, 0), LocalTime.of(9, 30)));
        doctor.reserveSlot(new TimeSlot(date, LocalTime.of(10, 0), LocalTime.of(11, 0)));
        int initialReservedCount = doctor.getReservedSlots().size();

        // Only 09:30-10:00 (adjacent, unbuffered) is free inside [09:00-11:00]
        Optional<TimeSlot> found = allocator.findAvailableSlot(doctor, date, 30, start, end);
        assertTrue(found != null, allocator.allocatorName() + " must never return null Optional");
        assertTrue(found.isPresent(),
                allocator.allocatorName() + " must find the free 09:30-10:00 slot (no postcondition weakening)");

        TimeSlot slot = found.get();
        assertEquals(date, slot.getDate(), "Slot date must match");
        assertEquals(30L, slot.durationMinutes(), "Slot duration must match requested 30 min");
        assertTrue(!slot.getStartTime().isBefore(start) && !slot.getEndTime().isAfter(end),
                "Slot must stay inside [windowStart, windowEnd]");
        assertTrue(doctor.isAvailable(slot), "Returned slot must be conflict-free");
        assertEquals(initialReservedCount, doctor.getReservedSlots().size(),
                allocator.allocatorName() + " violated pure-query clause by mutating reservedSlots");

        // When completely booked, must return Optional.empty()
        doctor.reserveSlot(new TimeSlot(date, LocalTime.of(9, 30), LocalTime.of(10, 0)));
        Optional<TimeSlot> none = allocator.findAvailableSlot(doctor, date, 30, start, end);
        assertTrue(none != null && none.isEmpty(),
                allocator.allocatorName() + " must return Optional.empty() when window is full");

        // Precondition enforcement on invalid window
        assertThrows(PreconditionException.class,
                () -> allocator.findAvailableSlot(doctor, date, 30, LocalTime.of(7, 0), LocalTime.of(9, 0)),
                allocator.allocatorName() + " must reject before-OPD-hours window");
    }

    private static void verifyFeePolicyContract(FeeCalculationPolicy policy) {
        Doctor doctor = new Doctor(DoctorId.of("DOC-8001"), "Dr. Menon",
                Specialization.CARDIOLOGY, DepartmentId.of("DEPT-CAR"), Money.inr(1200));
        Patient youngUninsured = new Patient(PatientId.of("PAT-8001"), "Aditi",
                LocalDate.of(2000, 1, 10), "A+",
                new ContactInfo("9876543210", "aditi@example.com", "Addr 1"), false, List.of());
        Patient seniorInsured = new Patient(PatientId.of("PAT-8002"), "Mohan",
                LocalDate.of(1955, 1, 10), "O+",
                new ContactInfo("9876543211", "mohan@example.com", "Addr 2"), true, List.of());

        TimeSlot slot = new TimeSlot(LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(10, 30));
        Money zero = Money.zero(doctor.getBaseConsultationFee().getCurrency());
        Money upperBound = doctor.getBaseConsultationFee().times(FeeCalculationPolicy.MAX_CONTRACT_MULTIPLIER);

        for (Patient patient : List.of(youngUninsured, seniorInsured)) {
            for (AppointmentType type : AppointmentType.values()) {
                Money fee = policy.calculateFee(patient, doctor, slot, type);
                assertTrue(fee != null, policy.policyName() + " returned null fee");
                assertEquals(doctor.getBaseConsultationFee().getCurrency(), fee.getCurrency(),
                        policy.policyName() + " must preserve currency");
                assertTrue(fee.compareTo(zero) >= 0, policy.policyName() + " returned negative fee");
                assertTrue(fee.compareTo(upperBound) <= 0,
                        policy.policyName() + " violated LSP upper bound");
            }
        }
    }

    private static void verifyNotificationChannelContract(NotificationChannel channel) {
        Patient patient = new Patient(PatientId.of("PAT-8010"), "Deepa",
                LocalDate.of(1994, 4, 20), "B+",
                new ContactInfo("+919900112233", "deepa@example.com", "HSR Layout"), false, List.of());

        NotificationChannel.DeliveryReceipt receipt =
                channel.send(patient, "Booking Update", "Confirmed for tomorrow.");
        assertTrue(receipt != null, "Receipt must not be null");
        assertTrue(!receipt.getChannelName().isBlank(), "Channel name must not be blank");
        assertTrue(!receipt.getDestination().isBlank(), "Destination must not be blank");
        assertTrue(receipt.getSentAt() != null, "Sent timestamp must not be null");
    }

    private static <T extends Throwable> T assertAndCapture(Class<T> expectedType, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            if (expectedType.isInstance(t)) {
                return expectedType.cast(t);
            }
            throw new AssertionError("Expected " + expectedType.getSimpleName()
                    + " but got " + t.getClass().getSimpleName());
        }
        throw new AssertionError("Expected " + expectedType.getSimpleName() + " to be thrown");
    }
}
