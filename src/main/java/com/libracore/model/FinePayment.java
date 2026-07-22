package com.libracore.model;

import com.libracore.exception.ValidationException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Domain entity representing a penalty fine generated for overdue borrow periods.
 */
public final class FinePayment {
    private final Long id;
    private final BorrowTransaction borrowTransaction;
    private final BigDecimal fineAmount;
    private final BigDecimal paidAmount;
    private final PaymentStatus paymentStatus;
    private final LocalDateTime paidAt; // Can be null if unpaid or partially paid

    private FinePayment(Builder builder) {
        this.id = builder.id;
        this.borrowTransaction = builder.borrowTransaction;
        this.fineAmount = builder.fineAmount;
        this.paidAmount = builder.paidAmount;
        this.paymentStatus = builder.paymentStatus;
        this.paidAt = builder.paidAt;
    }

    public Long getId() {
        return id;
    }

    public BorrowTransaction getBorrowTransaction() {
        return borrowTransaction;
    }

    public BigDecimal getFineAmount() {
        return fineAmount;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FinePayment that = (FinePayment) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "FinePayment{" +
                "id=" + id +
                ", borrowTransaction=" + (borrowTransaction != null ? borrowTransaction.getId() : "null") +
                ", fineAmount=" + fineAmount +
                ", paidAmount=" + paidAmount +
                ", paymentStatus=" + paymentStatus +
                ", paidAt=" + paidAt +
                '}';
    }

    /**
     * Builder for the FinePayment entity.
     */
    public static class Builder {
        private Long id;
        private BorrowTransaction borrowTransaction;
        private BigDecimal fineAmount = BigDecimal.ZERO;
        private BigDecimal paidAmount = BigDecimal.ZERO;
        private PaymentStatus paymentStatus = PaymentStatus.UNPAID;
        private LocalDateTime paidAt;

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder borrowTransaction(BorrowTransaction borrowTransaction) {
            this.borrowTransaction = borrowTransaction;
            return this;
        }

        public Builder fineAmount(BigDecimal fineAmount) {
            this.fineAmount = fineAmount;
            return this;
        }

        public Builder paidAmount(BigDecimal paidAmount) {
            this.paidAmount = paidAmount;
            return this;
        }

        public Builder paymentStatus(PaymentStatus paymentStatus) {
            this.paymentStatus = paymentStatus;
            return this;
        }

        public Builder paidAt(LocalDateTime paidAt) {
            this.paidAt = paidAt;
            return this;
        }

        /**
         * Validates fields and constructs a FinePayment entity.
         *
         * @return a FinePayment entity.
         * @throws ValidationException if validations fail.
         */
        public FinePayment build() {
            validate();
            return new FinePayment(this);
        }

        private void validate() {
            if (borrowTransaction == null) {
                throw new ValidationException("Fine payment must associate with a BorrowTransaction.");
            }
            if (fineAmount == null || fineAmount.compareTo(BigDecimal.ZERO) < 0) {
                throw new ValidationException("Fine amount must be zero or a positive decimal value.");
            }
            if (paidAmount == null || paidAmount.compareTo(BigDecimal.ZERO) < 0) {
                throw new ValidationException("Paid fine amount must be zero or a positive decimal value.");
            }
            if (paidAmount.compareTo(fineAmount) > 0) {
                throw new ValidationException("Paid amount cannot exceed the total fine amount.");
            }
            if (paymentStatus == null) {
                throw new ValidationException("Payment status cannot be null.");
            }
            if (paymentStatus == PaymentStatus.PAID && paidAmount.compareTo(fineAmount) != 0) {
                throw new ValidationException("Payment status cannot be PAID unless paid amount matches the fine amount.");
            }
        }
    }
}
