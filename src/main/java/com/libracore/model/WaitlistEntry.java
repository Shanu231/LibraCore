package com.libracore.model;

import com.libracore.exception.ValidationException;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Domain entity representing a user in the waitlist queue for an unavailable book.
 */
public final class WaitlistEntry {
    private final Long id;
    private final User user;
    private final Book book;
    private final int queuePosition;
    private final LocalDateTime joinedAt;

    private WaitlistEntry(Builder builder) {
        this.id = builder.id;
        this.user = builder.user;
        this.book = builder.book;
        this.queuePosition = builder.queuePosition;
        this.joinedAt = builder.joinedAt;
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

    public int getQueuePosition() {
        return queuePosition;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        WaitlistEntry that = (WaitlistEntry) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "WaitlistEntry{" +
                "id=" + id +
                ", user=" + (user != null ? user.getUsername() : "null") +
                ", book=" + (book != null ? book.getTitle() : "null") +
                ", queuePosition=" + queuePosition +
                ", joinedAt=" + joinedAt +
                '}';
    }

    /**
     * Builder for the WaitlistEntry entity.
     */
    public static class Builder {
        private Long id;
        private User user;
        private Book book;
        private int queuePosition = 1;
        private LocalDateTime joinedAt = LocalDateTime.now();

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

        public Builder queuePosition(int queuePosition) {
            this.queuePosition = queuePosition;
            return this;
        }

        public Builder joinedAt(LocalDateTime joinedAt) {
            this.joinedAt = joinedAt;
            return this;
        }

        /**
         * Validates fields and constructs a WaitlistEntry entity.
         *
         * @return a WaitlistEntry entity.
         * @throws ValidationException if validations fail.
         */
        public WaitlistEntry build() {
            validate();
            return new WaitlistEntry(this);
        }

        private void validate() {
            if (user == null) {
                throw new ValidationException("Waitlist entry must associate with a User.");
            }
            if (book == null) {
                throw new ValidationException("Waitlist entry must associate with a Book.");
            }
            if (queuePosition <= 0) {
                throw new ValidationException("Queue position must be a positive integer greater than zero.");
            }
            if (joinedAt == null) {
                throw new ValidationException("Joined timestamp cannot be null.");
            }
        }
    }
}
