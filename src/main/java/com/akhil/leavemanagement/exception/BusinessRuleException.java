package com.akhil.leavemanagement.exception;

/**
 * Thrown when a request is well formed but breaks a business rule,
 * for example applying for more days than the employee has left.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
