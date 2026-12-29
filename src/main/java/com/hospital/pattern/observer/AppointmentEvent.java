package com.hospital.pattern.observer;

import com.hospital.domain.entity.Appointment;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Patient;

import java.time.LocalDateTime;

/**
 * Sealed domain event hierarchy emitted during appointment lifecycle transitions.
 */
public sealed interface AppointmentEvent permits
        AppointmentEvent.AppointmentConfirmed,
        AppointmentEvent.AppointmentRescheduled,
        AppointmentEvent.AppointmentCompleted,
        AppointmentEvent.AppointmentCancelled {

    Appointment appointment();
    Patient patient();
    Doctor doctor();
    LocalDateTime occurredAt();

    record AppointmentConfirmed(
            Appointment appointment,
            Patient patient,
            Doctor doctor,
            LocalDateTime occurredAt) implements AppointmentEvent {
    }

    record AppointmentRescheduled(
            Appointment appointment,
            Patient patient,
            Doctor doctor,
            LocalDateTime occurredAt) implements AppointmentEvent {
    }

    record AppointmentCompleted(
            Appointment appointment,
            Patient patient,
            Doctor doctor,
            LocalDateTime occurredAt) implements AppointmentEvent {
    }

    record AppointmentCancelled(
            Appointment appointment,
            Patient patient,
            Doctor doctor,
            String reason,
            LocalDateTime occurredAt) implements AppointmentEvent {
    }
}
