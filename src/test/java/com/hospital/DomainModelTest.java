package com.hospital;

import com.hospital.contract.PreconditionException;
import com.hospital.domain.entity.Appointment;
import com.hospital.domain.entity.AppointmentState;
import com.hospital.domain.entity.AppointmentStatus;
import com.hospital.domain.entity.AppointmentType;
import com.hospital.domain.entity.ConsultationBill;
import com.hospital.domain.entity.Department;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.entity.Specialization;
import com.hospital.domain.value.AppointmentId;
import com.hospital.domain.value.BillId;
import com.hospital.domain.value.ContactInfo;
import com.hospital.domain.value.DepartmentId;
import com.hospital.domain.value.DoctorId;
import com.hospital.domain.value.Money;
import com.hospital.domain.value.PatientId;
import com.hospital.domain.value.TimeSlot;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.hospital.TestAssert.assertEquals;
import static com.hospital.TestAssert.assertThrows;
import static com.hospital.TestAssert.assertTrue;

/**
 * Verifies CO1 (M1 Modelling I) concepts: invariants, encapsulation, immutable Money
 * (paise as long with plus/minus/times/allocate), typed IDs, entity identity vs value
 * equality, PECS collections, and sealed state hierarchies.
 */
public class DomainModelTest {

    public static TestAssert runAll() {
        TestAssert runner = new TestAssert();
        runner.run("CO1: Immutable Money (paise long) Plus/Minus/Times/Allocate", DomainModelTest::testImmutableMoney);
        runner.run("CO1: Typed IDs & Safe HashMap Cache Keys", DomainModelTest::testTypedIdsAndHashContract);
        runner.run("CO1: Patient Defensive Copy, PECS & Entity Identity", DomainModelTest::testPatientEncapsulationAndPecs);
        runner.run("CO1: Department & Doctor Slot Overlap Protection", DomainModelTest::testDoctorSlotEncapsulation);
        runner.run("CO1: Sealed AppointmentState & Immutable Bill", DomainModelTest::testSealedAppointmentAndBill);
        return runner;
    }

    public static void main(String[] args) {
        TestAssert r = runAll();
        System.out.println("\nDomainModelTest: " + r.getPassed() + " passed, " + r.getFailed() + " failed.");
        if (r.getFailed() > 0) System.exit(1);
    }

    private static void testImmutableMoney() {
        Money fee = Money.inr("800.00");
        Money tax = Money.inr("40.00");
        Money total = fee.plus(tax);

        assertEquals(80000L, fee.getMinorUnits(), "800 rupees must equal 80000 paise");
        assertEquals(Money.inr("800.00"), fee, "Original Money instance must remain unchanged");
        assertEquals(Money.inr("840.00"), total, "plus() must equal 840.00");
        assertEquals(Money.inr("120.00"), fee.percentage(new BigDecimal("15")), "15% of 800 must equal 120.00");
        assertEquals(Money.inr("1600.00"), fee.times(2L), "times(2) must equal 1600.00");

        // Binary floating-point failure avoided (0.10 + 0.20 == 0.30 exact in paise)
        assertEquals(Money.inr("0.30"), Money.inr("0.10").plus(Money.inr("0.20")),
                "0.10 + 0.20 must equal exact 0.30 without IEEE-754 drift");

        // Penny-exact allocate(3) over INR 100.00 -> 33.34, 33.33, 33.33
        List<Money> shares = Money.inr("100.00").allocate(3);
        assertEquals(3, shares.size(), "Allocate(3) must produce 3 shares");
        assertEquals(Money.inr("33.34"), shares.get(0), "First share absorbs extra paisa");
        assertEquals(Money.inr("33.33"), shares.get(1), "Second share gets base paise");
        assertEquals(Money.inr("33.33"), shares.get(2), "Third share gets base paise");

        assertThrows(PreconditionException.class, () -> Money.inr("-10"), "Negative Money must fail");
        assertThrows(PreconditionException.class, () -> fee.plus(Money.usd(10)), "Currency mismatch must fail");
        assertThrows(PreconditionException.class, () -> fee.minus(Money.inr("900")), "Negative difference must fail");
    }

    private static void testTypedIdsAndHashContract() {
        PatientId p1 = PatientId.of("pat-1001");
        PatientId p2 = PatientId.of("PAT-1001");
        DoctorId d1 = DoctorId.of("DOC-1001");

        assertEquals(p1, p2, "Normalized PatientIds must match");
        assertEquals(p1.hashCode(), p2.hashCode(), "Equal typed IDs must share hashCode");
        assertTrue(!p1.equals(d1), "PatientId must never equal DoctorId");

        // Value equality & hash contract as safe Map cache keys
        Map<Money, String> feeBandCache = new HashMap<>();
        feeBandCache.put(Money.inr("500.00"), "Standard Band");
        assertEquals("Standard Band", feeBandCache.get(Money.inr(500)),
                "Value-equal Money instances must work as HashMap cache keys");

        assertThrows(PreconditionException.class, () -> PatientId.of("DOC-1001"), "Wrong prefix must fail");
        assertThrows(PreconditionException.class, () -> DoctorId.of("DOC-1"), "Too short DoctorId must fail");
        assertThrows(PreconditionException.class, () -> DepartmentId.of("BAD"), "Invalid DepartmentId must fail");
        assertThrows(PreconditionException.class, () -> AppointmentId.of("APT-1"), "Invalid AppointmentId must fail");
        assertThrows(PreconditionException.class, () -> BillId.of("BILL-1"), "Invalid BillId must fail");
    }

    private static void testPatientEncapsulationAndPecs() {
        List<String> inputAllergies = new ArrayList<>();
        inputAllergies.add("Penicillin");
        Patient patient = new Patient(
                PatientId.of("PAT-3001"),
                "Sneha Rao",
                LocalDate.of(1998, 5, 20),
                "B+",
                new ContactInfo("9876543210", "sneha@example.com", "Indiranagar"),
                false,
                inputAllergies
        );

        inputAllergies.add("Dust");
        assertEquals(1, patient.getAllergies().size(), "Caller list mutation must not affect Patient");
        assertThrows(UnsupportedOperationException.class, () -> patient.getAllergies().add("Latex"),
                "Allergy list getter must be unmodifiable");

        // PECS Producer-Extends & Consumer-Super verification
        patient.addAllergies(List.of("Pollen", "Sulfa"));
        List<CharSequence> exportedSink = new ArrayList<>();
        patient.copyAllergiesInto(exportedSink);
        assertEquals(3, exportedSink.size(), "PECS copyAllergiesInto must populate supertype sink");

        // Entity identity equality: same PatientId with updated contact info remains equal
        Patient updatedView = new Patient(
                PatientId.of("PAT-3001"),
                "Sneha Rao",
                LocalDate.of(1998, 5, 20),
                "B+",
                new ContactInfo("9999999999", "sneha.new@example.com", "Jayanagar"),
                true,
                List.of()
        );
        assertEquals(patient, updatedView, "Entities with identical typed ID must be equal");
        assertEquals(patient.hashCode(), updatedView.hashCode(), "Entity hashCode must match on ID");

        assertThrows(PreconditionException.class,
                () -> new Patient(PatientId.of("PAT-3002"), "Bad", LocalDate.now().plusDays(1),
                        "O+", new ContactInfo("9876543210", "a@b.com", "Addr"), false, List.of()),
                "Future DOB must fail");
    }

    private static void testDoctorSlotEncapsulation() {
        Department dept = new Department(DepartmentId.of("DEPT-ORT"), "Orthopedics", 2);
        Doctor doctor = new Doctor(DoctorId.of("DOC-2002"), "Dr. Vikram Shetty",
                Specialization.ORTHOPEDICS, dept.getId(), Money.inr(700));
        dept.assignDoctor(doctor.getId());

        LocalDate tomorrow = LocalDate.now().plusDays(1);
        TimeSlot s1 = new TimeSlot(tomorrow, LocalTime.of(9, 0), LocalTime.of(9, 30));
        TimeSlot overlap = new TimeSlot(tomorrow, LocalTime.of(9, 15), LocalTime.of(9, 45));
        TimeSlot adjacent = new TimeSlot(tomorrow, LocalTime.of(9, 30), LocalTime.of(10, 0));

        doctor.reserveSlot(s1);
        assertTrue(!doctor.isAvailable(overlap), "Overlapping slot must be unavailable");
        assertTrue(doctor.isAvailable(adjacent), "Adjacent slot must remain available");
        assertThrows(PreconditionException.class, () -> doctor.reserveSlot(overlap),
                "Reserving overlapping slot must fail");
        assertThrows(UnsupportedOperationException.class, () -> doctor.getReservedSlots().clear(),
                "Reserved slots must be unmodifiable");

        // Custom specialization for newly added departments (e.g., Dentist)
        Department dentistDept = new Department(DepartmentId.of("DEPT-DEN"), "Dentist", 3);
        Specialization dentistUpper = Specialization.of("DENTIST");
        Specialization dentistMixed = Specialization.of("Dentist");
        assertEquals(dentistUpper, dentistMixed, "Specialization equality must normalize case");
        Doctor dentistDoc = new Doctor(DoctorId.of("DOC-1005"), "Dr. Tanmay Saini",
                dentistUpper, dentistDept.getId(), Money.inr(750));
        assertEquals("Dentist", dentistDoc.getSpecialization().getDisplayName(),
                "Custom specialization display name should format cleanly");
        assertThrows(PreconditionException.class, () -> Specialization.of("123!"),
                "Invalid specialization format must fail precondition");
    }

    private static void testSealedAppointmentAndBill() {
        TimeSlot slot = new TimeSlot(LocalDate.now().plusDays(2), LocalTime.of(11, 0), LocalTime.of(11, 30));
        Appointment appt = new Appointment(
                AppointmentId.of("APT-7001"),
                PatientId.of("PAT-4004"),
                DoctorId.of("DOC-3003"),
                DepartmentId.of("DEPT-GEN"),
                AppointmentType.STANDARD,
                slot,
                3,
                "Fever and cough"
        );

        assertTrue(appt.getState() instanceof AppointmentState.Requested, "Initial state must be Requested");
        assertEquals(AppointmentStatus.REQUESTED, appt.getStatus(), "Initial status must be REQUESTED");

        appt.confirm();
        assertTrue(appt.getState() instanceof AppointmentState.Confirmed, "Confirmed sealed state expected");

        ConsultationBill bill = new ConsultationBill(
                BillId.of("BILL-7001"), appt.getId(), appt.getPatientId(),
                Money.inr(500), Money.inr(450), "SeniorDiscount", "TXN-100");
        assertEquals(Money.inr("450.00"), bill.getNetPayable(), "Net payable must match");

        // Sealed Completed state guarantees non-blank notes
        assertThrows(PreconditionException.class,
                () -> new AppointmentState.Completed("   ", java.time.LocalDateTime.now()),
                "Sealed Completed state must forbid blank clinical notes");

        appt.complete("Prescribed antipyretic");
        assertTrue(appt.getState() instanceof AppointmentState.Completed, "Completed sealed state expected");
        assertEquals("Prescribed antipyretic", appt.getClinicalNotes(), "Clinical notes stored in sealed state");
        assertThrows(PreconditionException.class, () -> appt.cancel("Late cancel"),
                "Cannot cancel COMPLETED appointment");
    }
}
