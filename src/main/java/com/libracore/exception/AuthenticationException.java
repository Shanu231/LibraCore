package com.libracore.exception;

/**
 * Custom exception representing user login, session, or role authorization failures.
 */
public class AuthenticationException extends LibraCoreException {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs a new AuthenticationException with the specified detail message.
     *
     * @param message the detail message.
     */
    public AuthenticationException(String message) {
        super(message);
    }

    /**
     * Constructs a new AuthenticationException with the specified detail message and cause.
     *
     * @param message the detail message.
     * @param cause the cause of the exception.
     */
    public AuthenticationException(String message, Throwable cause) {
        super(message, cause);
    }
}
