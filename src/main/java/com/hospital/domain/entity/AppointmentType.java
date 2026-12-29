package com.hospital.domain.entity;

/**
 * Appointment categories with default slot durations used by {@code AppointmentFactory}.
 */
public enum AppointmentType {
    STANDARD(30),
    FOLLOW_UP(15),
    EMERGENCY(45);

    private final int defaultDurationMinutes;

    AppointmentType(int defaultDurationMinutes) {
        this.defaultDurationMinutes = defaultDurationMinutes;
    }

    public int getDefaultDurationMinutes() {
        return defaultDurationMinutes;
    }
}
