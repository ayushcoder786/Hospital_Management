package com.hospital.domain.value;

import com.hospital.contract.Contracts;

import java.util.regex.Pattern;

/**
 * Strongly typed immutable identifier for an {@code Appointment}.
 */
public final class AppointmentId {

    private static final Pattern FORMAT = Pattern.compile("^APT-[A-Z0-9]{4,12}$");
    private final String value;

    private AppointmentId(String value) {
        Contracts.requireNonBlank(value, "AppointmentId");
        String normalized = value.trim().toUpperCase();
        Contracts.require(FORMAT.matcher(normalized).matches(),
                "Invalid AppointmentId '" + value + "'. Expected format: APT-XXXX");
        this.value = normalized;
    }

    public static AppointmentId of(String value) {
        return new AppointmentId(value);
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        return (o instanceof AppointmentId other) && value.equals(other.value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @Override
    public String toString() {
        return value;
    }
}
