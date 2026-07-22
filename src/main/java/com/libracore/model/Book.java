package com.libracore.model;

import com.libracore.exception.ValidationException;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Domain entity representing a book in the library catalog.
 */
public final class Book {
    private final Long id;
    private final String isbn;
    private final String title;
    private final String author;
    private final String publisher;
    private final Integer publicationYear;
    private final Integer totalCopies;
    private int availableCopies; // Mutable for direct stock updates
    private final Category category;
    private final LocalDateTime createdAt;

    private Book(Builder builder) {
        this.id = builder.id;
        this.isbn = builder.isbn;
        this.title = builder.title;
        this.author = builder.author;
        this.publisher = builder.publisher;
        this.publicationYear = builder.publicationYear;
        this.totalCopies = builder.totalCopies;
        this.availableCopies = builder.availableCopies;
        this.category = builder.category;
        this.createdAt = builder.createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public String getPublisher() {
        return publisher;
    }

    public Integer getPublicationYear() {
        return publicationYear;
    }

    public Integer getTotalCopies() {
        return totalCopies;
    }

    public int getAvailableCopies() {
        return availableCopies;
    }

    public Category getCategory() {
        return category;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * Checks if the book is available for borrowing.
     *
     * @return true if availableCopies > 0, false otherwise.
     */
    public boolean isAvailable() {
        return availableCopies > 0;
    }

    /**
     * Increments the available copies of this book by 1.
     *
     * @throws IllegalStateException if availableCopies exceeds totalCopies.
     */
    public void increaseAvailableCopies() {
        if (availableCopies >= totalCopies) {
            throw new IllegalStateException("Available copies cannot exceed total copies.");
        }
        availableCopies++;
    }

    /**
     * Decrements the available copies of this book by 1.
     *
     * @throws IllegalStateException if availableCopies is 0.
     */
    public void decreaseAvailableCopies() {
        if (availableCopies <= 0) {
            throw new IllegalStateException("No available copies to decrease.");
        }
        availableCopies--;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Book book = (Book) o;
        return Objects.equals(id, book.id) &&
               Objects.equals(isbn, book.isbn);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, isbn);
    }

    @Override
    public String toString() {
        return "Book{" +
                "id=" + id +
                ", isbn='" + isbn + '\'' +
                ", title='" + title + '\'' +
                ", author='" + author + '\'' +
                ", publisher='" + publisher + '\'' +
                ", publicationYear=" + publicationYear +
                ", totalCopies=" + totalCopies +
                ", availableCopies=" + availableCopies +
                ", category=" + (category != null ? category.getName() : "null") +
                ", createdAt=" + createdAt +
                '}';
    }

    /**
     * Builder for the Book entity.
     */
    public static class Builder {
        private Long id;
        private String isbn;
        private String title;
        private String author;
        private String publisher;
        private Integer publicationYear;
        private Integer totalCopies = 1;
        private Integer availableCopies = 1;
        private Category category;
        private LocalDateTime createdAt = LocalDateTime.now();

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder isbn(String isbn) {
            this.isbn = isbn;
            return this;
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder author(String author) {
            this.author = author;
            return this;
        }

        public Builder publisher(String publisher) {
            this.publisher = publisher;
            return this;
        }

        public Builder publicationYear(Integer publicationYear) {
            this.publicationYear = publicationYear;
            return this;
        }

        public Builder totalCopies(Integer totalCopies) {
            this.totalCopies = totalCopies;
            return this;
        }

        public Builder availableCopies(Integer availableCopies) {
            this.availableCopies = availableCopies;
            return this;
        }

        public Builder category(Category category) {
            this.category = category;
            return this;
        }

        public Builder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        /**
         * Validates fields and constructs a Book entity.
         *
         * @return a Book entity.
         * @throws ValidationException if validations fail.
         */
        public Book build() {
            validate();
            return new Book(this);
        }

        private void validate() {
            if (isbn == null || isbn.trim().isEmpty()) {
                throw new ValidationException("Book ISBN cannot be null or empty.");
            }
            String cleanIsbn = isbn.trim();
            if (cleanIsbn.length() != 10 && cleanIsbn.length() != 13) {
                throw new ValidationException("Book ISBN must be exactly 10 or 13 characters.");
            }
            if (title == null || title.trim().isEmpty()) {
                throw new ValidationException("Book title cannot be null or empty.");
            }
            if (author == null || author.trim().isEmpty()) {
                throw new ValidationException("Book author cannot be null or empty.");
            }
            if (category == null) {
                throw new ValidationException("Book category association cannot be null.");
            }
            if (totalCopies == null || totalCopies < 0) {
                throw new ValidationException("Book total copies must be zero or positive.");
            }
            if (availableCopies == null || availableCopies < 0 || availableCopies > totalCopies) {
                throw new ValidationException("Book available copies must be between 0 and total copies.");
            }
            if (publicationYear == null || publicationYear < 0 || publicationYear > LocalDateTime.now().getYear() + 1) {
                throw new ValidationException("Book publication year is invalid.");
            }
        }
    }
}
