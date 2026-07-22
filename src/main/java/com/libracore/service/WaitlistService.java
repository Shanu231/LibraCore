package com.libracore.service;

import com.libracore.model.WaitlistEntry;
import java.util.List;
import java.util.Optional;

/**
 * Service contract for Waitlist management.
 */
public interface WaitlistService {

    /**
     * Adds a user to the waitlist queue for an unavailable book.
     *
     * @param userId target user ID.
     * @param bookId target book ID.
     * @return the created WaitlistEntry.
     */
    WaitlistEntry addToWaitlist(Long userId, Long bookId);

    /**
     * Removes a user from a book's waitlist queue and reorders subsequent positions.
     *
     * @param userId target user ID.
     * @param bookId target book ID.
     */
    void removeFromWaitlist(Long userId, Long bookId);

    /**
     * Retrieves the top candidate in the waitlist queue for a book.
     *
     * @param bookId target book ID.
     * @return an Optional wrapping the next WaitlistEntry.
     */
    Optional<WaitlistEntry> getNextInQueue(Long bookId);

    /**
     * Retrieves the sorted waitlist queue entries for a book.
     *
     * @param bookId target book ID.
     * @return a list of waitlist entries.
     */
    List<WaitlistEntry> getQueueForBook(Long bookId);
}
