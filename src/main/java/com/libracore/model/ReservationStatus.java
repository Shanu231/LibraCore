package com.libracore.model;

/**
 * Represents states of a book reservation hold.
 */
public enum ReservationStatus {
    /**
     * Reservation is active and waiting for book pickup or fulfillment.
     */
    PENDING,

    /**
     * Book has been picked up, fulfilling the reservation.
     */
    FULFILLED,

    /**
     * Reservation hold period expired without pickup.
     */
    EXPIRED,

    /**
     * Reservation was cancelled by user or library administrator.
     */
    CANCELLED
}
