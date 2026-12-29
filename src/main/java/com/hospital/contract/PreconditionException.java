package com.hospital.contract;

/**
 * Thrown when a caller violates a method's precondition (@pre).
 */
public class PreconditionException extends ContractViolationException {

    public PreconditionException(String message) {
        super("PRECONDITION (Caller broke @pre)", message);
    }
}
