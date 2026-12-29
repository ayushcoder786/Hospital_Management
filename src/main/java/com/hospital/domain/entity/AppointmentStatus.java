package com.hospital.domain.entity;

/**
 * Lifecycle states of a hospital appointment.
 */
public enum AppointmentStatus {
    REQUESTED,
    CONFIRMED,
    COMPLETED,
    CANCELLED,
    NO_SHOW
}
