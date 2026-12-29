package com.hospital.policy;

import com.hospital.domain.entity.Doctor;
import com.hospital.domain.value.TimeSlot;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

/**
 * Prefers a slot with a 15-minute clinical turnaround buffer before/after existing bookings;
 * falls back to any conflict-free slot inside the window so the {@link SlotAllocator}
 * postcondition is never weakened (LSP compliant).
 */
public class BufferedGapSlotAllocator implements SlotAllocator {

    private static final int BUFFER_MINUTES = 15;

    @Override
    public String allocatorName() {
        return "BufferedGapPreferred";
    }

    @Override
    public Optional<TimeSlot> findAvailableSlot(
            Doctor doctor,
            LocalDate date,
            int durationMinutes,
            LocalTime windowStart,
            LocalTime windowEnd) {
        EarliestSlotAllocator.validatePreconditions(doctor, date, durationMinutes, windowStart, windowEnd);

        // Pass 1: Look for a slot that leaves a 15-minute sanitization/prep buffer on both sides
        Optional<TimeSlot> fallback = Optional.empty();
        LocalTime cursor = windowStart;
        while (!cursor.plusMinutes(durationMinutes).isAfter(windowEnd)) {
            TimeSlot candidate = new TimeSlot(date, cursor, cursor.plusMinutes(durationMinutes));
            if (doctor.isAvailable(candidate)) {
                if (fallback.isEmpty()) {
                    fallback = Optional.of(candidate);
                }
                if (hasTurnaroundBuffer(doctor, candidate)) {
                    EarliestSlotAllocator.verifyPostconditions(
                            doctor, date, durationMinutes, windowStart, windowEnd, candidate);
                    return Optional.of(candidate);
                }
            }
            cursor = cursor.plusMinutes(STEP_MINUTES);
        }

        // Pass 2: Preserve LSP postcondition by returning unbuffered conflict-free fallback if needed
        fallback.ifPresent(slot -> EarliestSlotAllocator.verifyPostconditions(
                doctor, date, durationMinutes, windowStart, windowEnd, slot));
        return fallback;
    }

    private boolean hasTurnaroundBuffer(Doctor doctor, TimeSlot candidate) {
        LocalTime bufferedStart = candidate.getStartTime().minusMinutes(BUFFER_MINUTES);
        LocalTime bufferedEnd = candidate.getEndTime().plusMinutes(BUFFER_MINUTES);
        if (bufferedStart.isAfter(candidate.getStartTime())) {
            bufferedStart = LocalTime.MIN;
        }
        if (bufferedEnd.isBefore(candidate.getEndTime())) {
            bufferedEnd = LocalTime.MAX;
        }
        TimeSlot padded = new TimeSlot(candidate.getDate(), bufferedStart, bufferedEnd);
        return doctor.isAvailable(padded);
    }
}
