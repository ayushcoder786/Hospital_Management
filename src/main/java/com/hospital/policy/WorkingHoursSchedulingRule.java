package com.hospital.policy;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.value.TimeSlot;

import java.time.LocalTime;

/**
 * Enforces hospital OPD hours (08:00 - 20:00) and slot durations (15 - 120 minutes).
 */
public class WorkingHoursSchedulingRule implements SchedulingRule {

    private static final LocalTime OPENING_TIME = LocalTime.of(8, 0);
    private static final LocalTime CLOSING_TIME = LocalTime.of(20, 0);

    @Override
    public RuleEvaluation evaluate(Doctor doctor, TimeSlot slot) {
        Contracts.requireNonNull(doctor, "doctor");
        Contracts.requireNonNull(slot, "slot");

        RuleEvaluation evaluation;
        if (slot.getStartTime().isBefore(OPENING_TIME) || slot.getEndTime().isAfter(CLOSING_TIME)) {
            evaluation = RuleEvaluation.reject("Slot outside OPD working hours (08:00-20:00): " + slot);
        } else if (slot.durationMinutes() < 15 || slot.durationMinutes() > 120) {
            evaluation = RuleEvaluation.reject(
                    "Slot duration must be between 15 and 120 minutes: " + slot.durationMinutes());
        } else {
            evaluation = RuleEvaluation.allow();
        }

        Contracts.ensure(evaluation != null && !evaluation.getReason().isBlank(),
                "RuleEvaluation postcondition violated");
        return evaluation;
    }
}
