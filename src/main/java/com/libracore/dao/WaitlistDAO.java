package com.libracore.dao;

import com.libracore.model.WaitlistEntry;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object interface for WaitlistEntry entity.
 */
public interface WaitlistDAO extends GenericDAO<WaitlistEntry, Long> {

    /**
     * Resolves the entire waiting queue for a specific book ordered by joining date.
     *
     * @param bookId the book's identifier.
     * @return a list of waitlist entries.
     */
    List<WaitlistEntry> findByBookId(Long bookId);

    /**
     * Finds a user's entry for a book waitlist.
     *
     * @param userId the user's identifier.
     * @param bookId the book's identifier.
     * @return an Optional wrapping the waitlist entry, or empty.
     */
    Optional<WaitlistEntry> findByUserAndBook(Long userId, Long bookId);

    /**
     * Resolves the next incremented queue position for a book's waitlist.
     *
     * @param bookId the book's identifier.
     * @return the next queue position index.
     */
    int getNextQueuePosition(Long bookId);

    /**
     * Removes a user from a book's waitlist queue and reorders subsequent entries.
     *
     * @param userId the user's identifier.
     * @param bookId the book's identifier.
     */
    void removeUserFromWaitlist(Long userId, Long bookId);

    /**
     * Performs a batch update of queue positions for a list of waitlist entries.
     *
     * @param entries the list of waitlist entries with new queue positions.
     */
    void updateQueuePositions(List<WaitlistEntry> entries);
}
