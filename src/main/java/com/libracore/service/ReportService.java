package com.libracore.service;

import com.libracore.model.Book;
import java.io.Writer;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Service contract for system reporting and CSV exports.
 */
public interface ReportService {

    /**
     * Resolves dashboard statistics (e.g. total books, active checkouts, total users).
     *
     * @return a map of metrics.
     */
    Map<String, Object> getDashboardStatistics();

    /**
     * Finds the most frequently borrowed books.
     *
     * @param limit maximum books count.
     * @return a list of books.
     */
    List<Book> getMostBorrowedBooks(int limit);

    /**
     * Finds the least borrowed books in the catalog.
     *
     * @param limit maximum books count.
     * @return a list of books.
     */
    List<Book> getLeastBorrowedBooks(int limit);

    /**
     * Computes monthly checkouts count trends.
     *
     * @return a map of Year-Month strings to borrowing counts.
     */
    Map<String, Integer> getMonthlyBorrowingTrends();

    /**
     * Resolves totals regarding unpaid vs collected fine balances.
     *
     * @return a map containing fine details.
     */
    Map<String, BigDecimal> getFineCollectionReport();

    /**
     * Exports the current catalog inventory list to CSV format.
     *
     * @param writer the target writer.
     */
    void exportBooksReportToCsv(Writer writer);

    /**
     * Exports the system fine payment history list to CSV format.
     *
     * @param writer the target writer.
     */
    void exportFinesReportToCsv(Writer writer);
}
