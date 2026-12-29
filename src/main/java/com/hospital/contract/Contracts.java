package com.hospital.contract;

/**
 * Explicit Design-by-Contract verification helper for preconditions, postconditions, and invariants.
 */
public final class Contracts {

    private Contracts() {
    }

    public static void require(boolean condition, String message) {
        if (!condition) {
            throw new PreconditionException(message);
        }
    }

    public static <T> T requireNonNull(T value, String name) {
        if (value == null) {
            throw new PreconditionException(name + " must not be null");
        }
        return value;
    }

    public static void requireNonBlank(String value, String name) {
        requireNonNull(value, name);
        if (value.trim().isEmpty()) {
            throw new PreconditionException(name + " must not be blank");
        }
    }

    public static void ensure(boolean condition, String message) {
        if (!condition) {
            throw new PostconditionException(message);
        }
    }

    public static void invariant(boolean condition, String message) {
        if (!condition) {
            throw new InvariantException(message);
        }
    }
}
