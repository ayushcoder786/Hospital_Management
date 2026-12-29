package com.hospital.domain.entity;

/**
 * Clinical specializations offered by the hospital.
 */
public enum Specialization {
    CARDIOLOGY("Cardiology"),
    NEUROLOGY("Neurology"),
    ORTHOPEDICS("Orthopedics"),
    PEDIATRICS("Pediatrics"),
    GENERAL_MEDICINE("General Medicine"),
    DERMATOLOGY("Dermatology");

    private final String displayName;

    Specialization(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
