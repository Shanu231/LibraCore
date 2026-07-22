package com.libracore.exception;

/**
 * Custom exception representing unique value conflicts (e.g. duplicate username, email, or ISBN).
 */
public class DuplicateEntityException extends LibraCoreException {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs a new DuplicateEntityException with the specified detail message.
     *
     * @param message the detail message.
     */
    public DuplicateEntityException(String message) {
        super(message);
    }
}
