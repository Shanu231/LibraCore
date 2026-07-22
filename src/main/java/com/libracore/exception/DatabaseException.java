package com.libracore.exception;

/**
 * Custom exception representing database errors.
 * Wraps low-level JDBC {@link java.sql.SQLException} occurrences to protect architectural layering.
 */
public class DatabaseException extends LibraCoreException {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs a new DatabaseException with the specified detail message.
     *
     * @param message the detail message.
     */
    public DatabaseException(String message) {
        super(message);
    }

    /**
     * Constructs a new DatabaseException with the specified detail message and cause.
     *
     * @param message the detail message.
     * @param cause the cause (typically a SQLException).
     */
    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
