package com.libracore.model;

import com.libracore.exception.ValidationException;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Domain entity representing a book borrowing event.
 */
public final class BorrowTransaction {
    private final Long id;
    private final User user;
    private final Book book;
    private final LocalDate borrowDate;
    private final LocalDate dueDate;
    private final LocalDate returnDate; // Can be null if not returned yet
    private final TransactionStatus status;
    private final int renewalCount;

    private BorrowTransaction(Builder builder) {
        this.id = builder.id;
        this.user = builder.user;
        this.book = builder.book;
        this.borrowDate = builder.borrowDate;
        this.dueDate = builder.dueDate;
        this.returnDate = builder.returnDate;
        this.status = builder.status;
        this.renewalCount = builder.renewalCount;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Book getBook() {
        return book;
    }

    public LocalDate getBorrowDate() {
        return borrowDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public int getRenewalCount() {
        return renewalCount;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BorrowTransaction that = (BorrowTransaction) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "BorrowTransaction{" +
                "id=" + id +
                ", user=" + (user != null ? user.getUsername() : "null") +
                ", book=" + (book != null ? book.getTitle() : "null") +
                ", borrowDate=" + borrowDate +
                ", dueDate=" + dueDate +
                ", returnDate=" + returnDate +
                ", status=" + status +
                ", renewalCount=" + renewalCount +
                '}';
    }

    /**
     * Builder for the BorrowTransaction entity.
     */
    public static class Builder {
        private Long id;
        private User user;
        private Book book;
        private LocalDate borrowDate = LocalDate.now();
        private LocalDate dueDate = LocalDate.now().plusDays(14);
        private LocalDate returnDate;
        private TransactionStatus status = TransactionStatus.ISSUED;
        private int renewalCount = 0;

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder user(User user) {
            this.user = user;
            return this;
        }

        public Builder book(Book book) {
            this.book = book;
            return this;
        }

        public Builder borrowDate(LocalDate borrowDate) {
            this.borrowDate = borrowDate;
            return this;
        }

        public Builder dueDate(LocalDate dueDate) {
            this.dueDate = dueDate;
            return this;
        }

        public Builder returnDate(LocalDate returnDate) {
            this.returnDate = returnDate;
            return this;
        }

        public Builder status(TransactionStatus status) {
            this.status = status;
            return this;
        }

        public Builder renewalCount(int renewalCount) {
            this.renewalCount = renewalCount;
            return this;
        }

        /**
         * Validates fields and constructs a BorrowTransaction entity.
         *
         * @return a BorrowTransaction entity.
         * @throws ValidationException if validations fail.
         */
        public BorrowTransaction build() {
            validate();
            return new BorrowTransaction(this);
        }

        private void validate() {
            if (user == null) {
                throw new ValidationException("Borrow transaction must associate with a User.");
            }
            if (book == null) {
                throw new ValidationException("Borrow transaction must associate with a Book.");
            }
            if (borrowDate == null) {
                throw new ValidationException("Borrow date cannot be null.");
            }
            if (dueDate == null) {
                throw new ValidationException("Due date cannot be null.");
            }
            if (dueDate.isBefore(borrowDate)) {
                throw new ValidationException("Due date cannot be before the borrow date.");
            }
            if (returnDate != null && returnDate.isBefore(borrowDate)) {
                throw new ValidationException("Return date cannot be before the borrow date.");
            }
            if (status == null) {
                throw new ValidationException("Transaction status cannot be null.");
            }
            if (renewalCount < 0 || renewalCount > 3) {
                throw new ValidationException("Renewal count must be between 0 and 3.");
            }
        }
    }
}
