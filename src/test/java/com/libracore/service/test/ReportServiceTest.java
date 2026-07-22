package com.libracore.service.test;

import com.libracore.dao.BookDAO;
import com.libracore.dao.BorrowTransactionDAO;
import com.libracore.dao.FinePaymentDAO;
import com.libracore.dao.UserDAO;
import com.libracore.model.*;
import com.libracore.service.ReportService;
import com.libracore.service.impl.ReportServiceImpl;
import com.libracore.test.TestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.StringWriter;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Unit tests for ReportServiceImpl using Mockito.
 */
@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock private BookDAO bookDAO;
    @Mock private UserDAO userDAO;
    @Mock private BorrowTransactionDAO borrowTransactionDAO;
    @Mock private FinePaymentDAO finePaymentDAO;

    private ReportService reportService;
    private User student;
    private Category category;
    private Book book;

    @BeforeEach
    void setUp() {
        reportService = new ReportServiceImpl(bookDAO, userDAO, borrowTransactionDAO, finePaymentDAO);
        student = TestDataFactory.createStudent(1L, "student01");
        category = TestDataFactory.createCategory(1, "Literature");
        book = TestDataFactory.createBook(1L, "9780134494166", category);
    }

    @Test
    void testGetDashboardStatistics_Success() {
        when(bookDAO.countBooks(null, null)).thenReturn(100);
        when(userDAO.findAll()).thenReturn(List.of(student));
        
        BorrowTransaction tx = TestDataFactory.createTransaction(1L, student, book);
        when(borrowTransactionDAO.findAll()).thenReturn(List.of(tx));

        FinePayment fine = new FinePayment.Builder()
                .borrowTransaction(tx)
                .fineAmount(BigDecimal.TEN)
                .paidAmount(BigDecimal.valueOf(4.00))
                .paymentStatus(PaymentStatus.PARTIALLY_PAID)
                .build();
        when(finePaymentDAO.findAll()).thenReturn(List.of(fine));

        Map<String, Object> stats = reportService.getDashboardStatistics();

        assertThat(stats).isNotNull();
        assertThat(stats.get("totalBooks")).isEqualTo(100L);
        assertThat(stats.get("totalUsers")).isEqualTo(1L);
        assertThat(stats.get("activeLoans")).isEqualTo(1L);
        assertThat(stats.get("totalFinesCollected")).isEqualTo(BigDecimal.valueOf(4.00));
        assertThat(stats.get("outstandingFines")).isEqualTo(BigDecimal.valueOf(6.00)); // 10.00 - 4.00 = 6.00
    }

    @Test
    void testGetMostBorrowedBooks() {
        Book otherBook = TestDataFactory.createBook(2L, "9780134494100", category);
        
        BorrowTransaction tx1 = TestDataFactory.createTransaction(1L, student, book);
        BorrowTransaction tx2 = TestDataFactory.createTransaction(2L, student, book);
        BorrowTransaction tx3 = TestDataFactory.createTransaction(3L, student, otherBook);

        when(borrowTransactionDAO.findAll()).thenReturn(List.of(tx1, tx2, tx3));

        List<Book> list = reportService.getMostBorrowedBooks(5);

        assertThat(list).hasSize(2);
        // "book" has 2 checkouts, "otherBook" has 1 checkout => "book" must be first
        assertThat(list.get(0)).isEqualTo(book);
        assertThat(list.get(1)).isEqualTo(otherBook);
    }

    @Test
    void testExportBooksReportToCsv() {
        when(bookDAO.findAll()).thenReturn(List.of(book));

        StringWriter writer = new StringWriter();
        reportService.exportBooksReportToCsv(writer);

        String csvOutput = writer.toString();
        assertThat(csvOutput)
                .contains("Book ID,ISBN,Title,Author,Publisher,Publication Year,Total Copies,Available Copies,Category")
                .contains("Clean Architecture")
                .contains("9780134494166");
    }
}
