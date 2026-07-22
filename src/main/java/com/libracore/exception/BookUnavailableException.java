package com.libracore.exception;

/**
 * Custom exception indicating that a book is unavailable for check-out (zero stock).
 */
public class BookUnavailableException extends LibraCoreException {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs a new BookUnavailableException with the specified detail message.
     *
     * @param message the detail message.
     */
    public BookUnavailableException(String message) {
        super(message);
    }
}
