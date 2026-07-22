package com.libracore.exception;

/**
 * Custom exception indicating that a requested database entity was not found.
 */
public class EntityNotFoundException extends LibraCoreException {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs a new EntityNotFoundException with the specified detail message.
     *
     * @param message the detail message.
     */
    public EntityNotFoundException(String message) {
        super(message);
    }
}
