package com.libracore.model;

/**
 * Represents states of a borrowing transaction.
 */
public enum TransactionStatus {
    /**
     * Book has been issued and is currently out with the student.
     */
    ISSUED,

    /**
     * Book has been returned back to the library inventory.
     */
    RETURNED,

    /**
     * The return date has passed the due date and the book is overdue.
     */
    OVERDUE
}
