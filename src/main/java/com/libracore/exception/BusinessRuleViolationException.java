package com.libracore.exception;

/**
 * Custom exception representing domain rules failures (e.g. user suspended, borrow limit exceeded).
 */
public class BusinessRuleViolationException extends LibraCoreException {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs a new BusinessRuleViolationException with the specified detail message.
     *
     * @param message the detail message.
     */
    public BusinessRuleViolationException(String message) {
        super(message);
    }
}
