package com.libracore.service;

import com.libracore.model.Reservation;
import java.util.List;

/**
 * Service contract for managing book holds and reservations.
 */
public interface ReservationService {

    /**
     * Reserves a book hold for a user.
     *
     * @param userId target user ID.
     * @param bookId target book ID.
     * @return the created Reservation hold.
     */
    Reservation createReservation(Long userId, Long bookId);

    /**
     * Cancels an active reservation.
     *
     * @param reservationId unique reservation identifier.
     */
    void cancelReservation(Long reservationId);

    /**
     * Marks a reservation hold as fulfilled (book has been successfully issued).
     *
     * @param reservationId unique reservation identifier.
     */
    void fulfillReservation(Long reservationId);

    /**
     * Scans and updates expired pending reservations, freeing book inventory.
     */
    void processExpiredReservations();

    /**
     * Retrieves all reservations registered for a user.
     *
     * @param userId target user ID.
     * @return a list of reservations.
     */
    List<Reservation> getReservationsByUserId(Long userId);

    /**
     * Retrieves active pending reservations holds for a book.
     *
     * @param bookId target book ID.
     * @return a list of pending reservations.
     */
    List<Reservation> getPendingReservationsForBook(Long bookId);
}
