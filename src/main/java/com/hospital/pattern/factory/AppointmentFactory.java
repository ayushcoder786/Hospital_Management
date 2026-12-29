package com.hospital.pattern.factory;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.Appointment;
import com.hospital.domain.entity.AppointmentType;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.value.AppointmentId;
import com.hospital.domain.value.TimeSlot;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Factory Pattern: Creates properly initialized {@link Appointment} aggregates with
 * category-specific durations, clinical priorities, and sequential typed IDs.
 */
public class AppointmentFactory {

    private final AtomicInteger sequence = new AtomicInteger(1000);

    public Appointment createAppointment(
            Patient patient,
            Doctor doctor,
            AppointmentType type,
            LocalDate date,
            LocalTime startTime,
            String reasonForVisit) {
        Contracts.requireNonNull(patient, "patient");
        Contracts.requireNonNull(doctor, "doctor");
        Contracts.requireNonNull(type, "appointmentType");
        Contracts.requireNonNull(date, "date");
        Contracts.requireNonNull(startTime, "startTime");
        Contracts.requireNonBlank(reasonForVisit, "reasonForVisit");

        AppointmentId id = AppointmentId.of("APT-" + sequence.incrementAndGet());
        LocalTime endTime = startTime.plusMinutes(type.getDefaultDurationMinutes());
        TimeSlot slot = new TimeSlot(date, startTime, endTime);

        int priority = switch (type) {
            case EMERGENCY -> 1;
            case FOLLOW_UP -> 2;
            case STANDARD -> 3;
        };

        return new Appointment(
                id,
                patient.getId(),
                doctor.getId(),
                doctor.getDepartmentId(),
                type,
                slot,
                priority,
                reasonForVisit
        );
    }
}
