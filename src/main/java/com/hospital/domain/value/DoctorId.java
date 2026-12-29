package com.hospital.domain.value;

import com.hospital.contract.Contracts;

import java.util.regex.Pattern;

/**
 * Strongly typed immutable identifier for a {@code Doctor}.
 */
public final class DoctorId {

    private static final Pattern FORMAT = Pattern.compile("^DOC-[A-Z0-9]{4,12}$");
    private final String value;

    private DoctorId(String value) {
        Contracts.requireNonBlank(value, "DoctorId");
        String normalized = value.trim().toUpperCase();
        Contracts.require(FORMAT.matcher(normalized).matches(),
                "Invalid DoctorId '" + value + "'. Expected format: DOC-XXXX");
        this.value = normalized;
    }

    public static DoctorId of(String value) {
        return new DoctorId(value);
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        return (o instanceof DoctorId other) && value.equals(other.value);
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
