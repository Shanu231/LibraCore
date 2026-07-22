package com.libracore.service.impl;

import com.libracore.dao.BookDAO;
import com.libracore.dao.BorrowTransactionDAO;
import com.libracore.dao.FinePaymentDAO;
import com.libracore.dao.UserDAO;
import com.libracore.exception.DatabaseException;
import com.libracore.model.Book;
import com.libracore.model.BorrowTransaction;
import com.libracore.model.FinePayment;
import com.libracore.service.ReportService;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.Writer;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Implementation of ReportService using Apache Commons CSV.
 */
public final class ReportServiceImpl implements ReportService {

    private static final Logger logger = LogManager.getLogger(ReportServiceImpl.class);

    private final BookDAO bookDAO;
    private final UserDAO userDAO;
    private final BorrowTransactionDAO borrowTransactionDAO;
    private final FinePaymentDAO finePaymentDAO;

    /**
     * Constructs ReportServiceImpl.
     *
     * @param bookDAO injected Book DAO.
     * @param userDAO injected User DAO.
     * @param borrowTransactionDAO injected transaction DAO.
     * @param finePaymentDAO injected fine payment DAO.
     */
    public ReportServiceImpl(
            BookDAO bookDAO,
            UserDAO userDAO,
            BorrowTransactionDAO borrowTransactionDAO,
            FinePaymentDAO finePaymentDAO) {
        this.bookDAO = Objects.requireNonNull(bookDAO, "BookDAO must not be null.");
        this.userDAO = Objects.requireNonNull(userDAO, "UserDAO must not be null.");
        this.borrowTransactionDAO = Objects.requireNonNull(borrowTransactionDAO, "BorrowTransactionDAO must not be null.");
        this.finePaymentDAO = Objects.requireNonNull(finePaymentDAO, "FinePaymentDAO must not be null.");
    }

    @Override
    public Map<String, Object> getDashboardStatistics() {
        logger.debug("Generating dashboard statistics map.");
        Map<String, Object> stats = new HashMap<>();

        long booksCount = bookDAO.countBooks(null, null);
        long usersCount = userDAO.findAll().size();
        
        List<BorrowTransaction> transactions = borrowTransactionDAO.findAll();
        long activeLoans = transactions.stream()
                .filter(t -> t.getReturnDate() == null)
                .count();

        Map<String, BigDecimal> fineReport = getFineCollectionReport();

        stats.put("totalBooks", booksCount);
        stats.put("totalUsers", usersCount);
        stats.put("activeLoans", activeLoans);
        stats.put("totalFinesCollected", fineReport.get("totalPaid"));
        stats.put("outstandingFines", fineReport.get("totalUnpaid"));

        return stats;
    }

    @Override
    public List<Book> getMostBorrowedBooks(int limit) {
        logger.debug("Resolving top {} most borrowed books.", limit);
        List<BorrowTransaction> transactions = borrowTransactionDAO.findAll();
        
        // Group and count checkouts per book
        Map<Book, Long> checkoutCounts = transactions.stream()
                .collect(Collectors.groupingBy(BorrowTransaction::getBook, Collectors.counting()));

        return checkoutCounts.entrySet().stream()
                .sorted(Map.Entry.<Book, Long>comparingByValue().reversed())
                .limit(limit)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    @Override
    public List<Book> getLeastBorrowedBooks(int limit) {
        logger.debug("Resolving top {} least borrowed books.", limit);
        List<Book> allBooks = bookDAO.findAll();
        List<BorrowTransaction> transactions = borrowTransactionDAO.findAll();

        // Count checkout counts, mapping book ID to count
        Map<Long, Long> countsMap = transactions.stream()
                .collect(Collectors.groupingBy(t -> t.getBook().getId(), Collectors.counting()));

        // Sort ascending including books with 0 checkouts
        return allBooks.stream()
                .sorted(Comparator.comparingLong(b -> countsMap.getOrDefault(b.getId(), 0L)))
                .limit(limit)
                .collect(Collectors.toList());
    }

    @Override
    public Map<String, Integer> getMonthlyBorrowingTrends() {
        logger.debug("Generating monthly checkouts trend analysis.");
        List<BorrowTransaction> transactions = borrowTransactionDAO.findAll();
        Map<String, Integer> trends = new TreeMap<>(); // TreeMap keeps keys in sorting order

        for (BorrowTransaction t : transactions) {
            String key = t.getBorrowDate().getYear() + "-" + String.format("%02d", t.getBorrowDate().getMonthValue());
            trends.put(key, trends.getOrDefault(key, 0) + 1);
        }
        return trends;
    }

    @Override
    public Map<String, BigDecimal> getFineCollectionReport() {
        logger.debug("Aggregating fine collection balances.");
        List<FinePayment> payments = finePaymentDAO.findAll();
        BigDecimal totalFines = BigDecimal.ZERO;
        BigDecimal totalPaid = BigDecimal.ZERO;

        for (FinePayment p : payments) {
            totalFines = totalFines.add(p.getFineAmount());
            totalPaid = totalPaid.add(p.getPaidAmount());
        }

        BigDecimal unpaid = totalFines.subtract(totalPaid);
        Map<String, BigDecimal> report = new HashMap<>();
        report.put("totalFines", totalFines);
        report.put("totalPaid", totalPaid);
        report.put("totalUnpaid", unpaid);
        return report;
    }

    @Override
    public void exportBooksReportToCsv(Writer writer) {
        logger.info("Service request: Export book catalog report to CSV.");
        List<Book> books = bookDAO.findAll();

        CSVFormat csvFormat = CSVFormat.DEFAULT.builder()
                .setHeader("Book ID", "ISBN", "Title", "Author", "Publisher", "Publication Year", "Total Copies", "Available Copies", "Category")
                .build();

        try (CSVPrinter printer = new CSVPrinter(writer, csvFormat)) {
            for (Book b : books) {
                printer.printRecord(
                        b.getId(),
                        b.getIsbn(),
                        b.getTitle(),
                        b.getAuthor(),
                        b.getPublisher(),
                        b.getPublicationYear(),
                        b.getTotalCopies(),
                        b.getAvailableCopies(),
                        b.getCategory().getName()
                );
            }
            printer.flush();
            logger.info("Book report CSV generated and flushed successfully.");
        } catch (IOException e) {
            logger.error("Encountered exception while generating book CSV report", e);
            throw new DatabaseException("Failed to generate CSV export for book catalog report", e);
        }
    }

    @Override
    public void exportFinesReportToCsv(Writer writer) {
        logger.info("Service request: Export fine payment history report to CSV.");
        List<FinePayment> payments = finePaymentDAO.findAll();

        CSVFormat csvFormat = CSVFormat.DEFAULT.builder()
                .setHeader("Fine ID", "Transaction ID", "User", "Book", "Fine Amount", "Paid Amount", "Status", "Paid At")
                .build();

        try (CSVPrinter printer = new CSVPrinter(writer, csvFormat)) {
            for (FinePayment p : payments) {
                printer.printRecord(
                        p.getId(),
                        p.getBorrowTransaction().getId(),
                        p.getBorrowTransaction().getUser().getUsername(),
                        p.getBorrowTransaction().getBook().getTitle(),
                        p.getFineAmount(),
                        p.getPaidAmount(),
                        p.getPaymentStatus().name(),
                        p.getPaidAt() != null ? p.getPaidAt().toString() : "N/A"
                );
            }
            printer.flush();
            logger.info("Fines report CSV generated and flushed successfully.");
        } catch (IOException e) {
            logger.error("Encountered exception while generating fines CSV report", e);
            throw new DatabaseException("Failed to generate CSV export for fine payments report", e);
        }
    }
}
