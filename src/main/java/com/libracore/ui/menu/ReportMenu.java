package com.libracore.ui.menu;

import com.libracore.model.Book;
import com.libracore.ui.ServiceContext;
import com.libracore.ui.console.ConsolePrinter;
import com.libracore.ui.console.InputReader;
import com.libracore.ui.console.TableRenderer;
import com.libracore.ui.navigation.ApplicationNavigator;
import com.libracore.ui.navigation.Screen;

import java.io.File;
import java.io.FileWriter;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * CLI interface for reporting analytics and CSV data exports.
 */
public final class ReportMenu implements Screen {

    @Override
    public void show() {
        List<MenuOption> options = new ArrayList<>();
        options.add(new MenuOption("View Most Borrowed Books", this::mostBorrowed));
        options.add(new MenuOption("View Least Borrowed Books", this::leastBorrowed));
        options.add(new MenuOption("View Fines Collection Balance Summary", this::finesSummary));
        options.add(new MenuOption("Export Catalog Books to CSV Report", this::exportBooksCsv));
        options.add(new MenuOption("Export Fines Payments to CSV Report", this::exportFinesCsv));
        options.add(new MenuOption("Back to Dashboard", () -> ApplicationNavigator.getInstance().goBack()));

        MenuRenderer.renderMenu("ANALYTICS & SYSTEM REPORTS", options);
    }

    private void mostBorrowed() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("MOST BORROWED BOOKS");

        try {
            List<Book> list = ServiceContext.getInstance().getReportService().getMostBorrowedBooks(10);
            renderBooksTable(list);
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to fetch records: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void leastBorrowed() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("LEAST BORROWED BOOKS");

        try {
            List<Book> list = ServiceContext.getInstance().getReportService().getLeastBorrowedBooks(10);
            renderBooksTable(list);
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to fetch records: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void finesSummary() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("FINES ACCRUED & COLLECTED");

        try {
            Map<String, BigDecimal> fineReport = ServiceContext.getInstance().getReportService().getFineCollectionReport();
            ConsolePrinter.printField("Total Late Fees Accrued", "$" + fineReport.get("totalFines"));
            ConsolePrinter.printField("Total Fines Collected", "$" + fineReport.get("totalPaid"));
            ConsolePrinter.printField("Total Fines Outstanding", "$" + fineReport.get("totalUnpaid"));
            ConsolePrinter.printDoubleLine();
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to fetch metrics: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void exportBooksCsv() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("EXPORT CATALOG REPORT");
        File dir = new File(System.getProperty("user.home"));
        File file = new File(dir, "libracore_books_catalog.csv");

        try (FileWriter writer = new FileWriter(file)) {
            ServiceContext.getInstance().getReportService().exportBooksReportToCsv(writer);
            ConsolePrinter.printSuccess("Catalog report successfully exported to: " + file.getAbsolutePath());
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to export report: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void exportFinesCsv() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("EXPORT FINES REPORT");
        File dir = new File(System.getProperty("user.home"));
        File file = new File(dir, "libracore_fines_report.csv");

        try (FileWriter writer = new FileWriter(file)) {
            ServiceContext.getInstance().getReportService().exportFinesReportToCsv(writer);
            ConsolePrinter.printSuccess("Fines report successfully exported to: " + file.getAbsolutePath());
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to export report: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void renderBooksTable(List<Book> list) {
        List<String> headers = List.of("ID", "ISBN", "Title", "Author", "Category", "Stock Count");
        List<List<String>> rows = new ArrayList<>();
        for (Book b : list) {
            rows.add(List.of(
                    String.valueOf(b.getId()),
                    b.getIsbn(),
                    b.getTitle(),
                    b.getAuthor(),
                    b.getCategory().getName(),
                    String.valueOf(b.getTotalCopies())
            ));
        }
        TableRenderer.renderTable(headers, rows);
    }
}
