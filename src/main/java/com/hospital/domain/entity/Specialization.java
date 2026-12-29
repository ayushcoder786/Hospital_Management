package com.hospital.domain.entity;

import com.hospital.contract.Contracts;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Immutable value object representing a doctor's clinical specialization.
 * Provides standard presets while allowing custom specializations for newly added
 * hospital departments (e.g., {@code Dentist}, {@code ENT}, {@code Ophthalmology}).
 *
 * <p><b>Class Invariants:</b>
 * <ol>
 *   <li>{@code normalizedCode} and {@code displayName} are never null or blank.</li>
 *   <li>Value equality compares {@code normalizedCode} case-insensitively.</li>
 * </ol>
 */
public final class Specialization {

    public static final Specialization CARDIOLOGY = new Specialization("CARDIOLOGY", "Cardiology");
    public static final Specialization NEUROLOGY = new Specialization("NEUROLOGY", "Neurology");
    public static final Specialization ORTHOPEDICS = new Specialization("ORTHOPEDICS", "Orthopedics");
    public static final Specialization PEDIATRICS = new Specialization("PEDIATRICS", "Pediatrics");
    public static final Specialization GENERAL_MEDICINE = new Specialization("GENERAL_MEDICINE", "General Medicine");
    public static final Specialization DERMATOLOGY = new Specialization("DERMATOLOGY", "Dermatology");

    private static final Pattern VALID_NAME = Pattern.compile("^[A-Za-z][A-Za-z0-9 _-]{1,49}$");

    private final String normalizedCode;
    private final String displayName;

    private Specialization(String normalizedCode, String displayName) {
        this.normalizedCode = normalizedCode;
        this.displayName = displayName;
    }

    public static Specialization of(String name) {
        Contracts.requireNonBlank(name, "specialization");
        String trimmed = name.trim().replaceAll("\\s+", " ");
        Contracts.require(VALID_NAME.matcher(trimmed).matches(),
                "Invalid specialization '" + name + "'. Use 2-50 letters/spaces (e.g., Cardiology, Dentist)");

        String code = trimmed.toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        for (Specialization preset : standardValues()) {
            if (preset.normalizedCode.equals(code)) {
                return preset;
            }
        }
        String pretty = toTitleCase(trimmed.replace('_', ' '));
        return new Specialization(code, pretty);
    }

    public static List<Specialization> standardValues() {
        return List.of(CARDIOLOGY, NEUROLOGY, ORTHOPEDICS, PEDIATRICS, GENERAL_MEDICINE, DERMATOLOGY);
    }

    public String getCode() {
        return normalizedCode;
    }

    public String getDisplayName() {
        return displayName;
    }

    private static String toTitleCase(String text) {
        String[] words = text.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(word.charAt(0)))
              .append(word.substring(1).toLowerCase(Locale.ROOT));
        }
        return sb.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Specialization other)) return false;
        return normalizedCode.equals(other.normalizedCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(normalizedCode);
    }

    @Override
    public String toString() {
        return normalizedCode;
    }
}
