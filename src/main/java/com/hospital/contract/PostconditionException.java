package com.hospital.contract;

/**
 * Thrown when a method fails to satisfy its promised postcondition (@post).
 */
public class PostconditionException extends ContractViolationException {

    public PostconditionException(String message) {
        super("POSTCONDITION (Implementer broke @post)", message);
    }
}
