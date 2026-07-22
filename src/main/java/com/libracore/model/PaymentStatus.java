package com.libracore.model;

/**
 * Represents states of late return fine payments.
 */
public enum PaymentStatus {
    /**
     * Fine balance is outstanding and unpaid.
     */
    UNPAID,

    /**
     * Partial payment has been received, balance remains.
     */
    PARTIALLY_PAID,

    /**
     * Fine has been completely paid off.
     */
    PAID
}
