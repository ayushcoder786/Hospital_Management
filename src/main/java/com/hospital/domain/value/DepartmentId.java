package com.hospital.domain.value;

import com.hospital.contract.Contracts;

import java.util.regex.Pattern;

/**
 * Strongly typed immutable identifier for a hospital {@code Department}.
 */
public final class DepartmentId {

    private static final Pattern FORMAT = Pattern.compile("^DEPT-[A-Z0-9]{3,10}$");
    private final String value;

    private DepartmentId(String value) {
        Contracts.requireNonBlank(value, "DepartmentId");
        String normalized = value.trim().toUpperCase();
        Contracts.require(FORMAT.matcher(normalized).matches(),
                "Invalid DepartmentId '" + value + "'. Expected format: DEPT-XXX");
        this.value = normalized;
    }

    public static DepartmentId of(String value) {
        return new DepartmentId(value);
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        return (o instanceof DepartmentId other) && value.equals(other.value);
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
