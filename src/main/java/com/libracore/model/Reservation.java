package com.libracore.model;

import com.libracore.exception.ValidationException;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Domain entity representing a book reservation hold.
 */
public final class Reservation {
    private final Long id;
    private final User user;
    private final Book book;
    private final LocalDateTime reservationDate;
    private final LocalDateTime expiryDate;
    private final ReservationStatus status;

    private Reservation(Builder builder) {
        this.id = builder.id;
        this.user = builder.user;
        this.book = builder.book;
        this.reservationDate = builder.reservationDate;
        this.expiryDate = builder.expiryDate;
        this.status = builder.status;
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

    public LocalDateTime getReservationDate() {
        return reservationDate;
    }

    public LocalDateTime getExpiryDate() {
        return expiryDate;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Reservation that = (Reservation) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Reservation{" +
                "id=" + id +
                ", user=" + (user != null ? user.getUsername() : "null") +
                ", book=" + (book != null ? book.getTitle() : "null") +
                ", reservationDate=" + reservationDate +
                ", expiryDate=" + expiryDate +
                ", status=" + status +
                '}';
    }

    /**
     * Builder for the Reservation entity.
     */
    public static class Builder {
        private Long id;
        private User user;
        private Book book;
        private LocalDateTime reservationDate = LocalDateTime.now();
        private LocalDateTime expiryDate = LocalDateTime.now().plusDays(3); // Holds default of 3 days
        private ReservationStatus status = ReservationStatus.PENDING;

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

        public Builder reservationDate(LocalDateTime reservationDate) {
            this.reservationDate = reservationDate;
            return this;
        }

        public Builder expiryDate(LocalDateTime expiryDate) {
            this.expiryDate = expiryDate;
            return this;
        }

        public Builder status(ReservationStatus status) {
            this.status = status;
            return this;
        }

        /**
         * Validates fields and constructs a Reservation entity.
         *
         * @return a Reservation entity.
         * @throws ValidationException if validations fail.
         */
        public Reservation build() {
            validate();
            return new Reservation(this);
        }

        private void validate() {
            if (user == null) {
                throw new ValidationException("Reservation must associate with a User.");
            }
            if (book == null) {
                throw new ValidationException("Reservation must associate with a Book.");
            }
            if (reservationDate == null) {
                throw new ValidationException("Reservation date cannot be null.");
            }
            if (expiryDate == null) {
                throw new ValidationException("Expiry date cannot be null.");
            }
            if (expiryDate.isBefore(reservationDate)) {
                throw new ValidationException("Expiry date cannot be before the reservation date.");
            }
            if (status == null) {
                throw new ValidationException("Reservation status cannot be null.");
            }
        }
    }
}
