package com.hospital.service;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.Appointment;
import com.hospital.domain.entity.AppointmentStatus;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.value.TimeSlot;
import com.hospital.policy.SchedulingRule;
import com.hospital.port.AppointmentRepository;

import java.util.List;

/**
 * Single Responsibility (SRP): Evaluates all {@link SchedulingRule} contracts and
 * repository-backed slot conflict checks for a doctor.
 */
public class ScheduleValidationService {

    private final AppointmentRepository appointmentRepository;
    private final List<SchedulingRule> schedulingRules;

    public ScheduleValidationService(
            AppointmentRepository appointmentRepository,
            List<SchedulingRule> schedulingRules) {
        this.appointmentRepository = Contracts.requireNonNull(appointmentRepository, "appointmentRepository");
        Contracts.requireNonNull(schedulingRules, "schedulingRules");
        Contracts.require(!schedulingRules.isEmpty(), "At least one scheduling rule is required");
        this.schedulingRules = List.copyOf(schedulingRules);
    }

    /**
     * @pre doctor != null && candidateSlot != null
     * @pre All configured SchedulingRules allow (doctor, candidateSlot)
     * @pre No active (non-cancelled) repository appointment overlaps candidateSlot
     */
    public void validateSlot(Doctor doctor, TimeSlot candidateSlot) {
        Contracts.requireNonNull(doctor, "doctor");
        Contracts.requireNonNull(candidateSlot, "candidateSlot");

        for (SchedulingRule rule : schedulingRules) {
            SchedulingRule.RuleEvaluation evaluation = rule.evaluate(doctor, candidateSlot);
            Contracts.require(evaluation.isAllowed(), evaluation.getReason());
        }

        List<Appointment> existingOnDate =
                appointmentRepository.findByDoctorAndDate(doctor.getId(), candidateSlot.getDate());
        for (Appointment existing : existingOnDate) {
            boolean active = existing.getStatus() != AppointmentStatus.CANCELLED;
            Contracts.require(!active || !existing.getSlot().overlapsWith(candidateSlot),
                    "Repository conflict: Doctor " + doctor.getId()
                            + " already has active appointment " + existing.getId()
                            + " during " + candidateSlot);
        }
    }
}
