package com.libracore.test;

import com.libracore.model.*;
import com.libracore.security.SecurityUtil;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Reusable test fixtures factory to avoid code duplication in testing suites.
 */
public final class TestDataFactory {

    private TestDataFactory() {
        // Prevent instantiation
    }

    public static User createStudent(Long id, String username) {
        return new User.Builder()
                .id(id)
                .fullName("John Doe")
                .username(username)
                .passwordHash(SecurityUtil.hashPassword("Password123!"))
                .email(username + "@student.libracore.com")
                .role(Role.STUDENT)
                .status("ACTIVE")
                .createdAt(LocalDateTime.now())
                .build();
    }

    public static User createAdmin(Long id, String username) {
        return new User.Builder()
                .id(id)
                .fullName("Admin User")
                .username(username)
                .passwordHash(SecurityUtil.hashPassword("Password123!"))
                .email(username + "@admin.libracore.com")
                .role(Role.ADMIN)
                .status("ACTIVE")
                .createdAt(LocalDateTime.now())
                .build();
    }

    public static Category createCategory(Integer id, String name) {
        return new Category.Builder()
                .id(id)
                .name(name)
                .description(name + " Genre")
                .build();
    }

    public static Book createBook(Long id, String isbn, Category category) {
        return new Book.Builder()
                .id(id)
                .title("Clean Architecture")
                .isbn(isbn)
                .author("Robert C. Martin")
                .publisher("Prentice Hall")
                .publicationYear(2017)
                .totalCopies(5)
                .availableCopies(5)
                .category(category)
                .createdAt(LocalDateTime.now())
                .build();
    }

    public static BorrowTransaction createTransaction(Long id, User user, Book book) {
        return new BorrowTransaction.Builder()
                .id(id)
                .user(user)
                .book(book)
                .borrowDate(LocalDate.now())
                .dueDate(LocalDate.now().plusDays(14))
                .status(TransactionStatus.ISSUED)
                .renewalCount(0)
                .build();
    }

    public static Reservation createReservation(Long id, User user, Book book) {
        return new Reservation.Builder()
                .id(id)
                .user(user)
                .book(book)
                .reservationDate(LocalDateTime.now())
                .expiryDate(LocalDateTime.now().plusDays(3))
                .status(ReservationStatus.PENDING)
                .build();
    }
}
