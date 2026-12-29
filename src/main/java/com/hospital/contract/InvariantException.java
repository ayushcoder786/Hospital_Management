package com.hospital.contract;

/**
 * Thrown when a domain entity or value object violates a class invariant (@invariant).
 */
public class InvariantException extends ContractViolationException {

    public InvariantException(String message) {
        super("INVARIANT (Implementer broke @invariant)", message);
    }
}
