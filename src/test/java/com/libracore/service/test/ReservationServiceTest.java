package com.libracore.service.test;

import com.libracore.dao.BookDAO;
import com.libracore.dao.ReservationDAO;
import com.libracore.dao.UserDAO;
import com.libracore.database.ConnectionPool;
import com.libracore.database.ConnectionProvider;
import com.libracore.exception.BookUnavailableException;
import com.libracore.exception.BusinessRuleViolationException;
import com.libracore.model.*;
import com.libracore.service.AuditService;
import com.libracore.service.ReservationService;
import com.libracore.service.impl.ReservationServiceImpl;
import com.libracore.test.TestDataFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Connection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for ReservationServiceImpl using Mockito.
 */
@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock private ReservationDAO reservationDAO;
    @Mock private UserDAO userDAO;
    @Mock private BookDAO bookDAO;
    @Mock private AuditService auditService;

    @Mock private ConnectionProvider connectionProvider;
    @Mock private Connection connection;

    private ReservationService reservationService;

    private User student;
    private Category category;
    private Book book;

    @BeforeEach
    void setUp() throws Exception {
        reservationService = new ReservationServiceImpl(reservationDAO, userDAO, bookDAO, auditService);

        // Bind mock connection provider to TransactionManager
        com.libracore.database.TransactionManager.setConnectionProvider(connectionProvider);
        when(connectionProvider.getConnection()).thenReturn(connection);

        student = TestDataFactory.createStudent(1L, "student01");
        category = TestDataFactory.createCategory(1, "Science");
        
        book = new Book.Builder()
                .id(1L)
                .title("Clean Architecture")
                .isbn("9780134494166")
                .author("Robert C. Martin")
                .publisher("Prentice Hall")
                .publicationYear(2017)
                .totalCopies(5)
                .availableCopies(4) // 1 copy checked out/reserved
                .category(category)
                .build();
    }

    @AfterEach
    void tearDown() {
        com.libracore.database.TransactionManager.setConnectionProvider(null);
    }

    @Test
    void testCreateReservation_Success() {
        when(userDAO.findById(1L)).thenReturn(Optional.of(student));
        when(bookDAO.findById(1L)).thenReturn(Optional.of(book));

        Reservation res = TestDataFactory.createReservation(10L, student, book);
        when(reservationDAO.save(any(Reservation.class))).thenReturn(res);

        Reservation result = reservationService.createReservation(1L, 1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(10L);
        verify(bookDAO).update(argThat(b -> b.getAvailableCopies() == 3)); // available copies decremented
        verify(reservationDAO).save(any(Reservation.class));
    }

    @Test
    void testCreateReservation_SuspendedUser_Failure() {
        User suspendedUser = new User.Builder()
                .id(1L)
                .fullName("Suspended Student")
                .username("suspended")
                .passwordHash(com.libracore.security.SecurityUtil.hashPassword("Password123!"))
                .email("suspended@student.com")
                .role(Role.STUDENT)
                .status("SUSPENDED")
                .build();

        when(userDAO.findById(1L)).thenReturn(Optional.of(suspendedUser));
        when(bookDAO.findById(1L)).thenReturn(Optional.of(book));

        assertThatThrownBy(() -> reservationService.createReservation(1L, 1L))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Suspended users cannot place reservations");
    }

    @Test
    void testCreateReservation_ZeroCopiesAvailable_Failure() {
        Book outOfStockBook = new Book.Builder()
                .id(1L)
                .title("Clean Architecture")
                .isbn("9780134494166")
                .author("Robert C. Martin")
                .totalCopies(5)
                .availableCopies(0)
                .category(category)
                .publicationYear(2017)
                .build();

        when(userDAO.findById(1L)).thenReturn(Optional.of(student));
        when(bookDAO.findById(1L)).thenReturn(Optional.of(outOfStockBook));

        assertThatThrownBy(() -> reservationService.createReservation(1L, 1L))
                .isInstanceOf(BookUnavailableException.class)
                .hasMessageContaining("No copies available for reservation");
    }

    @Test
    void testCancelReservation_Success() {
        Reservation res = TestDataFactory.createReservation(10L, student, book);
        when(reservationDAO.findById(10L)).thenReturn(Optional.of(res));

        reservationService.cancelReservation(10L);

        verify(bookDAO).update(argThat(b -> b.getAvailableCopies() == 5)); // stock incremented back
        verify(reservationDAO).update(argThat(r -> r.getStatus() == ReservationStatus.CANCELLED));
    }

    @Test
    void testProcessExpiredReservations_Success() {
        Reservation expiredRes = TestDataFactory.createReservation(12L, student, book);
        when(reservationDAO.findExpiredReservations()).thenReturn(List.of(expiredRes));

        reservationService.processExpiredReservations();

        verify(bookDAO).update(argThat(b -> b.getAvailableCopies() == 5)); // stock returned to pool
        verify(reservationDAO).update(argThat(r -> r.getStatus() == ReservationStatus.EXPIRED));
    }
}
