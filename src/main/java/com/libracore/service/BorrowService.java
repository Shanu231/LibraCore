package com.libracore.service;

import com.libracore.model.BorrowTransaction;
import com.libracore.model.FinePayment;
import java.math.BigDecimal;
import java.util.List;

/**
 * Service contract for book loan transactions and penalty fine processing.
 */
public interface BorrowService {

    /**
     * Issues a library book to a student.
     * Evaluates user status, current borrow count, duplicate borrows, outstanding fines,
     * and active reservations.
     *
     * @param userId the student's identifier.
     * @param bookId the book's identifier.
     * @return the created BorrowTransaction record.
     */
    BorrowTransaction borrowBook(Long userId, Long bookId);

    /**
     * Processes a book return.
     * Reclaims inventory and calculates late return fines.
     *
     * @param transactionId unique borrow transaction identifier.
     * @return the updated BorrowTransaction record.
     */
    BorrowTransaction returnBook(Long transactionId);

    /**
     * Extends a book loan period by 14 days.
     * Restricts renewals to a maximum of 3 times.
     *
     * @param transactionId unique borrow transaction identifier.
     * @return the updated BorrowTransaction record.
     */
    BorrowTransaction renewLoan(Long transactionId);

    /**
     * Calculates the penalty fine balance for a transaction if overdue.
     *
     * @param transactionId unique borrow transaction identifier.
     * @return the calculated FinePayment penalty.
     */
    FinePayment calculateFine(Long transactionId);

    /**
     * Registers a payment against an outstanding late return fine.
     *
     * @param transactionId unique borrow transaction identifier.
     * @param amount the payment amount.
     */
    void payFine(Long transactionId, BigDecimal amount);

    /**
     * Retrieves all active (unreturned) loans for a specific user.
     *
     * @param userId target user ID.
     * @return a list of active borrow transactions.
     */
    List<BorrowTransaction> getActiveLoansByUserId(Long userId);
}
