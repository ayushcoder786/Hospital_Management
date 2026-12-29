package com.hospital.domain.value;

import com.hospital.contract.Contracts;

import java.util.regex.Pattern;

/**
 * Strongly typed immutable identifier for a {@code Patient}.
 */
public final class PatientId {

    private static final Pattern FORMAT = Pattern.compile("^PAT-[A-Z0-9]{4,12}$");
    private final String value;

    private PatientId(String value) {
        Contracts.requireNonBlank(value, "PatientId");
        String normalized = value.trim().toUpperCase();
        Contracts.require(FORMAT.matcher(normalized).matches(),
                "Invalid PatientId '" + value + "'. Expected format: PAT-XXXX");
        this.value = normalized;
    }

    public static PatientId of(String value) {
        return new PatientId(value);
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        return (o instanceof PatientId other) && value.equals(other.value);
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
