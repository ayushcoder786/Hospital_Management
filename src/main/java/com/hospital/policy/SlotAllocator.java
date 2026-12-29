package com.hospital.policy;

import com.hospital.contract.RoleContract;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.value.TimeSlot;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

/**
 * Role interface for doctor availability slot allocation (CO2 Contract-First Design).
 *
 * <p><b>Six Contract Clauses (beyond the Java method signature):</b>
 * <ol>
 *   <li><b>Preconditions (@pre — caller responsibility):</b>
 *       {@code doctor != null}, {@code date != null}, {@code windowStart != null}, {@code windowEnd != null},
 *       {@code 15 <= durationMinutes <= 120}, OPD window {@code 08:00 <= windowStart < windowEnd <= 20:00},
 *       and {@code !windowStart.plusMinutes(durationMinutes).isAfter(windowEnd)}.</li>
 *   <li><b>Postconditions (@post — implementer guarantee):</b>
 *       If non-empty, the returned {@link TimeSlot} has {@code slot.getDate().equals(date)},
 *       {@code slot.durationMinutes() == durationMinutes}, lies completely inside
 *       {@code [windowStart, windowEnd]}, and satisfies {@code doctor.isAvailable(slot) == true}.
 *       If {@code Optional.empty()} is returned, no conflict-free candidate slot on the 15-minute
 *       grid fits inside {@code [windowStart, windowEnd]}.</li>
 *   <li><b>Invariant (@invariant):</b>
 *       The doctor's schedule remains free of overlapping slots before and after the call.</li>
 *   <li><b>Side-effect clause:</b>
 *       Pure query — implementations MUST NOT mutate {@code doctor.getReservedSlots()}.</li>
 *   <li><b>Failure semantics:</b>
 *       Violated preconditions throw {@link com.hospital.contract.PreconditionException};
 *       valid inputs MUST NOT throw unexpected runtime exceptions.</li>
 *   <li><b>Nullability &amp; Ordering:</b>
 *       Never returns {@code null} (always a non-null {@code Optional}).</li>
 * </ol>
 */
@RoleContract(actor = "Clinic Scheduling")
@FunctionalInterface
public interface SlotAllocator {

    LocalTime OPD_OPEN = LocalTime.of(8, 0);
    LocalTime OPD_CLOSE = LocalTime.of(20, 0);
    int STEP_MINUTES = 15;

    default String allocatorName() {
        return getClass().getSimpleName();
    }

    Optional<TimeSlot> findAvailableSlot(
            Doctor doctor,
            LocalDate date,
            int durationMinutes,
            LocalTime windowStart,
            LocalTime windowEnd);
}
