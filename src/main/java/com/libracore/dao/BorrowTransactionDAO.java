package com.libracore.dao;

import com.libracore.model.BorrowTransaction;
import java.util.List;

/**
 * Data Access Object interface for BorrowTransaction entity.
 */
public interface BorrowTransactionDAO extends GenericDAO<BorrowTransaction, Long> {

    /**
     * Finds active (unreturned) borrowing transactions for a specific user.
     *
     * @param userId the target user's identifier.
     * @return a list of active borrow transactions.
     */
    List<BorrowTransaction> findActiveByUserId(Long userId);

    /**
     * Finds borrowing transactions that are overdue (due date passed and status is OVERDUE).
     *
     * @return a list of overdue borrow transactions.
     */
    List<BorrowTransaction> findOverdueTransactions();
}
