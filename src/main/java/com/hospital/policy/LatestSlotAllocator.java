package com.hospital.policy;

import com.hospital.domain.entity.Doctor;
import com.hospital.domain.value.TimeSlot;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

/**
 * Allocates the latest available consultation slot scanning backward from {@code windowEnd}.
 * Strengthens search preference without altering base {@link SlotAllocator} preconditions or postconditions.
 */
public class LatestSlotAllocator implements SlotAllocator {

    @Override
    public String allocatorName() {
        return "LatestAvailable";
    }

    @Override
    public Optional<TimeSlot> findAvailableSlot(
            Doctor doctor,
            LocalDate date,
            int durationMinutes,
            LocalTime windowStart,
            LocalTime windowEnd) {
        EarliestSlotAllocator.validatePreconditions(doctor, date, durationMinutes, windowStart, windowEnd);

        LocalTime cursor = windowEnd.minusMinutes(durationMinutes);
        while (!cursor.isBefore(windowStart)) {
            TimeSlot candidate = new TimeSlot(date, cursor, cursor.plusMinutes(durationMinutes));
            if (doctor.isAvailable(candidate)) {
                EarliestSlotAllocator.verifyPostconditions(
                        doctor, date, durationMinutes, windowStart, windowEnd, candidate);
                return Optional.of(candidate);
            }
            cursor = cursor.minusMinutes(STEP_MINUTES);
        }
        return Optional.empty();
    }
}
