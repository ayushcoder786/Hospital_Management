package com.hospital.domain.value;

import com.hospital.contract.Contracts;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

/**
 * Immutable value object representing a doctor's consultation time slot.
 *
 * @invariant endTime.isAfter(startTime) && durationMinutes() > 0
 */
public final class TimeSlot {

    private final LocalDate date;
    private final LocalTime startTime;
    private final LocalTime endTime;

    public TimeSlot(LocalDate date, LocalTime startTime, LocalTime endTime) {
        this.date = Contracts.requireNonNull(date, "date");
        this.startTime = Contracts.requireNonNull(startTime, "startTime");
        this.endTime = Contracts.requireNonNull(endTime, "endTime");
        Contracts.require(endTime.isAfter(startTime),
                "End time (" + endTime + ") must be strictly after start time (" + startTime + ")");
        Contracts.invariant(durationMinutes() > 0, "Slot duration must be positive");
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public long durationMinutes() {
        return Duration.between(startTime, endTime).toMinutes();
    }

    /**
     * Adjacent slots (e.g., 10:00-10:30 and 10:30-11:00) do not overlap.
     */
    public boolean overlapsWith(TimeSlot other) {
        Contracts.requireNonNull(other, "other");
        if (!date.equals(other.date)) {
            return false;
        }
        return startTime.isBefore(other.endTime) && other.startTime.isBefore(endTime);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TimeSlot other)) return false;
        return date.equals(other.date)
                && startTime.equals(other.startTime)
                && endTime.equals(other.endTime);
    }

    @Override
    public int hashCode() {
        return Objects.hash(date, startTime, endTime);
    }

    @Override
    public String toString() {
        return date + " [" + startTime + " - " + endTime + "]";
    }
}
