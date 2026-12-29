package com.hospital.domain.value;

import com.hospital.contract.Contracts;

import java.util.regex.Pattern;

/**
 * Strongly typed immutable identifier for a {@code ConsultationBill}.
 */
public final class BillId {

    private static final Pattern FORMAT = Pattern.compile("^BILL-[A-Z0-9]{4,12}$");
    private final String value;

    private BillId(String value) {
        Contracts.requireNonBlank(value, "BillId");
        String normalized = value.trim().toUpperCase();
        Contracts.require(FORMAT.matcher(normalized).matches(),
                "Invalid BillId '" + value + "'. Expected format: BILL-XXXX");
        this.value = normalized;
    }

    public static BillId of(String value) {
        return new BillId(value);
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        return (o instanceof BillId other) && value.equals(other.value);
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
