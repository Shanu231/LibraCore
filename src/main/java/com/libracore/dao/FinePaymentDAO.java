package com.libracore.dao;

import com.libracore.model.FinePayment;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object interface for FinePayment entity.
 */
public interface FinePaymentDAO extends GenericDAO<FinePayment, Long> {

    /**
     * Finds a fine payment associated with a borrow transaction.
     *
     * @param transactionId the borrow transaction identifier.
     * @return an Optional wrapping the fine payment details, or empty.
     */
    Optional<FinePayment> findByTransactionId(Long transactionId);

    /**
     * Finds all unpaid or partially paid fine payments associated with a user.
     *
     * @param userId the user's identifier.
     * @return a list of outstanding fine payments.
     */
    List<FinePayment> findUnpaidFinesByUserId(Long userId);
}
