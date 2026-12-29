package com.hospital.policy;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.value.TimeSlot;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

/**
 * Allocates the earliest conflict-free consultation slot scanning forward in 15-minute steps.
 */
public class EarliestSlotAllocator implements SlotAllocator {

    @Override
    public String allocatorName() {
        return "EarliestAvailable";
    }

    @Override
    public Optional<TimeSlot> findAvailableSlot(
            Doctor doctor,
            LocalDate date,
            int durationMinutes,
            LocalTime windowStart,
            LocalTime windowEnd) {
        validatePreconditions(doctor, date, durationMinutes, windowStart, windowEnd);

        LocalTime cursor = windowStart;
        while (!cursor.plusMinutes(durationMinutes).isAfter(windowEnd)) {
            TimeSlot candidate = new TimeSlot(date, cursor, cursor.plusMinutes(durationMinutes));
            if (doctor.isAvailable(candidate)) {
                verifyPostconditions(doctor, date, durationMinutes, windowStart, windowEnd, candidate);
                return Optional.of(candidate);
            }
            cursor = cursor.plusMinutes(STEP_MINUTES);
        }
        return Optional.empty();
    }

    static void validatePreconditions(
            Doctor doctor, LocalDate date, int durationMinutes, LocalTime windowStart, LocalTime windowEnd) {
        Contracts.requireNonNull(doctor, "doctor");
        Contracts.requireNonNull(date, "date");
        Contracts.requireNonNull(windowStart, "windowStart");
        Contracts.requireNonNull(windowEnd, "windowEnd");
        Contracts.require(durationMinutes >= 15 && durationMinutes <= 120,
                "Duration must be between 15 and 120 minutes: " + durationMinutes);
        Contracts.require(!windowStart.isBefore(OPD_OPEN) && !windowEnd.isAfter(OPD_CLOSE),
                "Window must lie inside OPD hours (08:00-20:00)");
        Contracts.require(!windowStart.plusMinutes(durationMinutes).isAfter(windowEnd),
                "Search window is shorter than requested duration");
    }

    static void verifyPostconditions(
            Doctor doctor, LocalDate date, int durationMinutes,
            LocalTime windowStart, LocalTime windowEnd, TimeSlot chosen) {
        Contracts.ensure(chosen.getDate().equals(date), "Allocated slot date mismatch");
        Contracts.ensure(chosen.durationMinutes() == durationMinutes, "Allocated slot duration mismatch");
        Contracts.ensure(!chosen.getStartTime().isBefore(windowStart)
                && !chosen.getEndTime().isAfter(windowEnd), "Allocated slot outside search window");
        Contracts.ensure(doctor.isAvailable(chosen), "Allocated slot conflicts with doctor schedule");
    }
}
