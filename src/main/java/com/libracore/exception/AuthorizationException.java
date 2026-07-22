package com.libracore.exception;

/**
 * Custom exception representing role-based authorization or permission check failures.
 */
public class AuthorizationException extends LibraCoreException {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs a new AuthorizationException with the specified detail message.
     *
     * @param message the detail message.
     */
    public AuthorizationException(String message) {
        super(message);
    }
}
