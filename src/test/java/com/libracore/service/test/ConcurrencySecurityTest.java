package com.libracore.service.test;

import com.libracore.dao.BookDAO;
import com.libracore.dao.BorrowTransactionDAO;
import com.libracore.dao.FinePaymentDAO;
import com.libracore.dao.ReservationDAO;
import com.libracore.dao.UserDAO;
import com.libracore.dao.WaitlistDAO;
import com.libracore.database.ConnectionProvider;
import com.libracore.database.TransactionManager;
import com.libracore.exception.BookUnavailableException;
import com.libracore.model.Book;
import com.libracore.model.Category;
import com.libracore.model.User;
import com.libracore.service.AuditService;
import com.libracore.service.BorrowService;
import com.libracore.service.impl.BorrowServiceImpl;
import com.libracore.test.TestDataFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Connection;
import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ConcurrencySecurityTest {

    @Mock private BorrowTransactionDAO borrowTransactionDAO;
    @Mock private FinePaymentDAO finePaymentDAO;
    @Mock private BookDAO bookDAO;
    @Mock private UserDAO userDAO;
    @Mock private ReservationDAO reservationDAO;
    @Mock private WaitlistDAO waitlistDAO;
    @Mock private AuditService auditService;

    @Mock private ConnectionProvider connectionProvider;
    @Mock private Connection connection;

    private BorrowService borrowService;
    private User student;
    private Book book;

    @BeforeEach
    void setUp() throws Exception {
        borrowService = new BorrowServiceImpl(
                borrowTransactionDAO, finePaymentDAO, bookDAO, userDAO, reservationDAO, waitlistDAO, auditService
        );
        TransactionManager.setConnectionProvider(connectionProvider);
        lenient().when(connectionProvider.getConnection()).thenReturn(connection);

        student = TestDataFactory.createStudent(1L, "student01");
        Category category = TestDataFactory.createCategory(1, "CS");
        book = new Book.Builder()
                .id(1L)
                .title("Clean Architecture")
                .isbn("9780134494166")
                .author("Robert C. Martin")
                .publisher("Prentice Hall")
                .publicationYear(2017)
                .totalCopies(5)
                .availableCopies(1)
                .category(category)
                .build();
    }

    @AfterEach
    void tearDown() {
        TransactionManager.setConnectionProvider(null);
    }

    @Test
    void testConcurrentBorrows_PreventDoubleBooking() throws InterruptedException {
        when(userDAO.findById(1L)).thenReturn(Optional.of(student));
        when(bookDAO.findById(1L)).thenReturn(Optional.of(book));
        when(finePaymentDAO.findUnpaidFinesByUserId(1L)).thenReturn(Collections.emptyList());
        when(borrowTransactionDAO.findActiveByUserId(1L)).thenReturn(Collections.emptyList());
        when(reservationDAO.findPendingByBookId(1L)).thenReturn(Collections.emptyList());

        // Stub save & update to behave nicely during concurrent calls
        lenient().when(borrowTransactionDAO.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(bookDAO.update(any())).thenAnswer(invocation -> invocation.getArgument(0));

        int threadCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    latch.await();
                    borrowService.borrowBook(1L, 1L);
                    successCount.incrementAndGet();
                } catch (BookUnavailableException e) {
                    failureCount.incrementAndGet();
                } catch (Exception e) {
                    // other business validation failures
                }
            });
        }

        latch.countDown();
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);

        // Since available copies is 1, only 1 thread should successfully checkout the copy
        assertThat(successCount.get()).isEqualTo(1);
        // The remaining 9 threads should receive a BookUnavailableException
        assertThat(failureCount.get()).isEqualTo(threadCount - 1);
    }

    @Test
    void testDatabaseConfig_ResolvesPlaceholders() {
        com.libracore.database.DatabaseConfig config = com.libracore.database.DatabaseConfig.getInstance();
        String username = config.getProperty(com.libracore.database.DatabaseProperties.USERNAME);
        String password = config.getProperty(com.libracore.database.DatabaseProperties.PASSWORD);

        assertThat(username).isNotNull();
        assertThat(password).isNotNull();
    }
}
