package com.libracore.exception;

/**
 * Base unchecked exception for the LibraCore Enterprise Library Management System.
 * All domain-specific and system exceptions should inherit from this class.
 */
public class LibraCoreException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /**
     * Constructs a new LibraCoreException with the specified detail message.
     *
     * @param message the detail message.
     */
    public LibraCoreException(String message) {
        super(message);
    }

    /**
     * Constructs a new LibraCoreException with the specified detail message and cause.
     *
     * @param message the detail message.
     * @param cause the cause of the exception.
     */
    public LibraCoreException(String message, Throwable cause) {
        super(message, cause);
    }
}
