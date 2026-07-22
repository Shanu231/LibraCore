package com.libracore.dao;

import com.libracore.model.Reservation;
import java.util.List;

/**
 * Data Access Object interface for Reservation entity.
 */
public interface ReservationDAO extends GenericDAO<Reservation, Long> {

    /**
     * Finds reservations associated with a user.
     *
     * @param userId the user's identifier.
     * @return a list of reservations.
     */
    List<Reservation> findByUserId(Long userId);

    /**
     * Finds active PENDING reservations for a specific book.
     *
     * @param bookId the book's identifier.
     * @return a list of pending reservations.
     */
    List<Reservation> findPendingByBookId(Long bookId);

    /**
     * Finds reservations whose expiration timestamps have passed and are still PENDING.
     *
     * @return a list of expired reservations.
     */
    List<Reservation> findExpiredReservations();
}
