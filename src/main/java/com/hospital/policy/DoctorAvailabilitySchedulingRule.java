package com.hospital.policy;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.value.TimeSlot;

/**
 * Ensures the doctor has no overlapping appointment in the requested time slot.
 */
public class DoctorAvailabilitySchedulingRule implements SchedulingRule {

    @Override
    public RuleEvaluation evaluate(Doctor doctor, TimeSlot slot) {
        Contracts.requireNonNull(doctor, "doctor");
        Contracts.requireNonNull(slot, "slot");

        RuleEvaluation evaluation = doctor.isAvailable(slot)
                ? RuleEvaluation.allow()
                : RuleEvaluation.reject("Doctor " + doctor.getId() + " already booked during " + slot);

        Contracts.ensure(evaluation != null && !evaluation.getReason().isBlank(),
                "RuleEvaluation postcondition violated");
        return evaluation;
    }
}
