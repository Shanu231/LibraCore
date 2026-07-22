package com.libracore.exception;

/**
 * Custom exception representing domain model or business parameter validation failures.
 */
public class ValidationException extends LibraCoreException {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs a new ValidationException with the specified detail message.
     *
     * @param message the detail message.
     */
    public ValidationException(String message) {
        super(message);
    }

    /**
     * Constructs a new ValidationException with the specified detail message and cause.
     *
     * @param message the detail message.
     * @param cause the cause of the validation exception.
     */
    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
