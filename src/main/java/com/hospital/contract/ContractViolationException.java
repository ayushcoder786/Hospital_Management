package com.hospital.contract;

/**
 * Base runtime exception for Design-by-Contract (DbC) violations.
 */
public abstract class ContractViolationException extends RuntimeException {

    protected ContractViolationException(String kind, String message) {
        super("[" + kind + " VIOLATION] " + message);
    }
}
