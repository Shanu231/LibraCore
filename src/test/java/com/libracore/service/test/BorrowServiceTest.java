package com.libracore.service.test;

import com.libracore.dao.*;
import com.libracore.database.ConnectionPool;
import com.libracore.database.ConnectionProvider;
import com.libracore.exception.BookUnavailableException;
import com.libracore.exception.BusinessRuleViolationException;
import com.libracore.model.*;
import com.libracore.service.AuditService;
import com.libracore.service.BorrowService;
import com.libracore.service.impl.BorrowServiceImpl;
import com.libracore.test.TestDataFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for BorrowServiceImpl using Mockito.
 */
@ExtendWith(MockitoExtension.class)
class BorrowServiceTest {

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
    private Category category;
    private Book book;

    @BeforeEach
    void setUp() throws Exception {
        borrowService = new BorrowServiceImpl(
                borrowTransactionDAO, finePaymentDAO, bookDAO, userDAO, reservationDAO, waitlistDAO, auditService
        );

        // Bind mock connection provider to TransactionManager
        com.libracore.database.TransactionManager.setConnectionProvider(connectionProvider);
        when(connectionProvider.getConnection()).thenReturn(connection);

        student = TestDataFactory.createStudent(1L, "student01");
        category = TestDataFactory.createCategory(1, "Technology");
        
        book = new Book.Builder()
                .id(1L)
                .title("Clean Architecture")
                .isbn("9780134494166")
                .author("Robert C. Martin")
                .publisher("Prentice Hall")
                .publicationYear(2017)
                .totalCopies(5)
                .availableCopies(4) // 1 copy checked out
                .category(category)
                .build();
    }

    @AfterEach
    void tearDown() {
        com.libracore.database.TransactionManager.setConnectionProvider(null);
    }

    @Test
    void testBorrowBook_Success() {
        when(userDAO.findById(1L)).thenReturn(Optional.of(student));
        when(bookDAO.findById(1L)).thenReturn(Optional.of(book));
        when(finePaymentDAO.findUnpaidFinesByUserId(1L)).thenReturn(Collections.emptyList());
        when(borrowTransactionDAO.findActiveByUserId(1L)).thenReturn(Collections.emptyList());
        when(reservationDAO.findPendingByBookId(1L)).thenReturn(Collections.emptyList());
        
        BorrowTransaction tx = TestDataFactory.createTransaction(101L, student, book);
        when(borrowTransactionDAO.save(any(BorrowTransaction.class))).thenReturn(tx);

        BorrowTransaction result = borrowService.borrowBook(1L, 1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(101L);
        verify(bookDAO).update(argThat(b -> b.getAvailableCopies() == 3)); // stock decremented
        verify(borrowTransactionDAO).save(any(BorrowTransaction.class));
    }

    @Test
    void testBorrowBook_SuspendedUser_Failure() {
        User suspendedUser = new User.Builder()
                .id(1L)
                .fullName("Suspended User")
                .username("suspended")
                .passwordHash(com.libracore.security.SecurityUtil.hashPassword("Password123!"))
                .email("suspended@student.com")
                .role(Role.STUDENT)
                .status("SUSPENDED")
                .build();

        when(userDAO.findById(1L)).thenReturn(Optional.of(suspendedUser));
        when(bookDAO.findById(1L)).thenReturn(Optional.of(book));

        assertThatThrownBy(() -> borrowService.borrowBook(1L, 1L))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Suspended users are blocked");
    }

    @Test
    void testBorrowBook_UnpaidFines_Failure() {
        when(userDAO.findById(1L)).thenReturn(Optional.of(student));
        when(bookDAO.findById(1L)).thenReturn(Optional.of(book));
        
        BorrowTransaction tx = TestDataFactory.createTransaction(101L, student, book);
        FinePayment fine = new FinePayment.Builder()
                .id(1L)
                .borrowTransaction(tx)
                .fineAmount(BigDecimal.TEN)
                .paidAmount(BigDecimal.ZERO)
                .paymentStatus(PaymentStatus.UNPAID)
                .build();

        when(finePaymentDAO.findUnpaidFinesByUserId(1L)).thenReturn(List.of(fine));

        assertThatThrownBy(() -> borrowService.borrowBook(1L, 1L))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Outstanding unpaid late fees");
    }

    @Test
    void testBorrowBook_MaxBorrowLimit_Failure() {
        when(userDAO.findById(1L)).thenReturn(Optional.of(student));
        when(bookDAO.findById(1L)).thenReturn(Optional.of(book));
        when(finePaymentDAO.findUnpaidFinesByUserId(1L)).thenReturn(Collections.emptyList());

        List<BorrowTransaction> activeLoans = new ArrayList<>();
        for (long i = 1; i <= 5; i++) {
            activeLoans.add(TestDataFactory.createTransaction(i, student, book));
        }
        when(borrowTransactionDAO.findActiveByUserId(1L)).thenReturn(activeLoans);

        assertThatThrownBy(() -> borrowService.borrowBook(1L, 1L))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Maximum borrow limit reached");
    }

    @Test
    void testBorrowBook_ZeroCopies_Failure() {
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
        when(finePaymentDAO.findUnpaidFinesByUserId(1L)).thenReturn(Collections.emptyList());
        when(borrowTransactionDAO.findActiveByUserId(1L)).thenReturn(Collections.emptyList());
        when(reservationDAO.findPendingByBookId(1L)).thenReturn(Collections.emptyList());

        assertThatThrownBy(() -> borrowService.borrowBook(1L, 1L))
                .isInstanceOf(BookUnavailableException.class)
                .hasMessageContaining("No copies available");
    }

    @Test
    void testReturnBook_Success_WithoutFine() {
        BorrowTransaction tx = TestDataFactory.createTransaction(101L, student, book);
        when(borrowTransactionDAO.findById(101L)).thenReturn(Optional.of(tx));
        when(waitlistDAO.findByBookId(1L)).thenReturn(Collections.emptyList());

        BorrowTransaction updatedTx = new BorrowTransaction.Builder()
                .id(101L)
                .user(student)
                .book(book)
                .borrowDate(tx.getBorrowDate())
                .dueDate(tx.getDueDate())
                .returnDate(LocalDate.now())
                .status(TransactionStatus.RETURNED)
                .build();
        when(borrowTransactionDAO.update(any(BorrowTransaction.class))).thenReturn(updatedTx);

        BorrowTransaction result = borrowService.returnBook(101L);

        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo(TransactionStatus.RETURNED);
        verify(bookDAO).update(argThat(b -> b.getAvailableCopies() == 5)); // inventory stock reclaimed
        verify(finePaymentDAO, never()).save(any(FinePayment.class));
    }

    @Test
    void testReturnBook_Late_AccruesFine() {
        // Borrow date 20 days ago, due date 6 days ago => 6 days late
        LocalDate borrowDate = LocalDate.now().minusDays(20);
        LocalDate dueDate = LocalDate.now().minusDays(6);
        
        BorrowTransaction tx = new BorrowTransaction.Builder()
                .id(101L)
                .user(student)
                .book(book)
                .borrowDate(borrowDate)
                .dueDate(dueDate)
                .status(TransactionStatus.ISSUED)
                .renewalCount(0)
                .build();

        when(borrowTransactionDAO.findById(101L)).thenReturn(Optional.of(tx));
        when(waitlistDAO.findByBookId(1L)).thenReturn(Collections.emptyList());

        BorrowTransaction updatedTx = new BorrowTransaction.Builder()
                .id(101L)
                .user(student)
                .book(book)
                .borrowDate(borrowDate)
                .dueDate(dueDate)
                .returnDate(LocalDate.now())
                .status(TransactionStatus.RETURNED)
                .build();
        when(borrowTransactionDAO.update(any(BorrowTransaction.class))).thenReturn(updatedTx);

        borrowService.returnBook(101L);

        // 6 days * $0.50 = $3.00 fine
        verify(finePaymentDAO).save(argThat(f -> f.getFineAmount().compareTo(BigDecimal.valueOf(3.00)) == 0));
    }

    @Test
    void testRenewLoan_Success() {
        BorrowTransaction tx = TestDataFactory.createTransaction(101L, student, book);
        when(borrowTransactionDAO.findById(101L)).thenReturn(Optional.of(tx));
        when(waitlistDAO.findByBookId(1L)).thenReturn(Collections.emptyList());

        BorrowTransaction renewedTx = new BorrowTransaction.Builder()
                .id(101L)
                .user(student)
                .book(book)
                .borrowDate(tx.getBorrowDate())
                .dueDate(tx.getDueDate().plusDays(14))
                .status(TransactionStatus.ISSUED)
                .renewalCount(1)
                .build();
        when(borrowTransactionDAO.update(any(BorrowTransaction.class))).thenReturn(renewedTx);

        BorrowTransaction result = borrowService.renewLoan(101L);

        assertThat(result).isNotNull();
        assertThat(result.getRenewalCount()).isEqualTo(1);
        verify(borrowTransactionDAO).update(any(BorrowTransaction.class));
    }

    @Test
    void testRenewLoan_MaxRenewalLimit_Failure() {
        BorrowTransaction maxRenewedTx = new BorrowTransaction.Builder()
                .id(101L)
                .user(student)
                .book(book)
                .borrowDate(LocalDate.now().minusDays(30))
                .dueDate(LocalDate.now().plusDays(2))
                .status(TransactionStatus.ISSUED)
                .renewalCount(3) // reached limit
                .build();

        when(borrowTransactionDAO.findById(101L)).thenReturn(Optional.of(maxRenewedTx));

        assertThatThrownBy(() -> borrowService.renewLoan(101L))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Maximum renewal limit of 3 reached");
    }
}
