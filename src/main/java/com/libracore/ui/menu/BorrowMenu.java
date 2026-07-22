package com.libracore.ui.menu;

import com.libracore.model.BorrowTransaction;
import com.libracore.model.Reservation;
import com.libracore.model.Role;
import com.libracore.ui.ApplicationUI;
import com.libracore.ui.ServiceContext;
import com.libracore.ui.console.ConsolePrinter;
import com.libracore.ui.console.InputReader;
import com.libracore.ui.console.TableRenderer;
import com.libracore.ui.navigation.ApplicationNavigator;
import com.libracore.ui.navigation.Screen;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * CLI interface for borrowing loans, returns, fine tracking, and reservation holds.
 */
public final class BorrowMenu implements Screen {

    @Override
    public void show() {
        Role role = ApplicationUI.getCurrentSession().getUser().getRole();
        List<MenuOption> options = new ArrayList<>();

        if (role == Role.ADMIN || role == Role.LIBRARIAN) {
            options.add(new MenuOption("Issue Book Checkout", this::issueBook));
            options.add(new MenuOption("Process Book Return", this::returnBook));
            options.add(new MenuOption("Renew Active Book Loan", this::renewLoan));
            options.add(new MenuOption("Record Late Fine Payment", this::payFine));
            options.add(new MenuOption("View Student Active Loans", this::viewStudentLoans));
        } else {
            // Student View
            options.add(new MenuOption("View My Active Loans", this::viewMyActiveLoans));
            options.add(new MenuOption("Reserve Book Hold", this::reserveBook));
            options.add(new MenuOption("View My Active Holds", this::viewMyReservations));
            options.add(new MenuOption("Cancel Reservation Hold", this::cancelReservation));
        }

        options.add(new MenuOption("Back to Dashboard", () -> ApplicationNavigator.getInstance().goBack()));

        MenuRenderer.renderMenu("CIRCULATION DESK", options);
    }

    private void issueBook() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("ISSUE BOOK LOAN");
        long userId = InputReader.readInt("Enter Student User ID: ");
        long bookId = InputReader.readInt("Enter Book ID: ");

        try {
            ServiceContext.getInstance().getBorrowService().borrowBook(userId, bookId);
            ConsolePrinter.printSuccess("Book successfully checked out!");
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to issue checkout: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void returnBook() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("RETURN BOOK");
        long txId = InputReader.readInt("Enter Loan Transaction ID: ");

        try {
            ServiceContext.getInstance().getBorrowService().returnBook(txId);
            ConsolePrinter.printSuccess("Book returned and inventory updated!");
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to complete return: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void renewLoan() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("RENEW ACTIVE LOAN");
        long txId = InputReader.readInt("Enter Loan Transaction ID: ");

        try {
            ServiceContext.getInstance().getBorrowService().renewLoan(txId);
            ConsolePrinter.printSuccess("Loan period extended by 14 days successfully.");
        } catch (Exception e) {
            ConsolePrinter.printError("Renewal failed: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void payFine() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("PAY LATE PENALTY FINE");
        long txId = InputReader.readInt("Enter Loan Transaction ID: ");
        double amt = InputReader.readInt("Enter Payment Amount ($): "); // ReadInt and wrap is fine, or cast

        try {
            ServiceContext.getInstance().getBorrowService().payFine(txId, BigDecimal.valueOf(amt));
            ConsolePrinter.printSuccess("Fine payment processed successfully!");
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to record fine payment: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void viewStudentLoans() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("ACTIVE STUDENT LOANS");
        long userId = InputReader.readInt("Enter Student User ID: ");

        try {
            List<BorrowTransaction> loans = ServiceContext.getInstance().getBorrowService().getActiveLoansByUserId(userId);
            renderLoansTable(loans);
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to fetch user loan history: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void viewMyActiveLoans() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("MY ACTIVE LOANS");
        long userId = ApplicationUI.getCurrentSession().getUser().getId();

        try {
            List<BorrowTransaction> loans = ServiceContext.getInstance().getBorrowService().getActiveLoansByUserId(userId);
            renderLoansTable(loans);
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to fetch loans: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void reserveBook() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("RESERVE BOOK HOLD");
        long bookId = InputReader.readInt("Enter Book ID: ");
        long userId = ApplicationUI.getCurrentSession().getUser().getId();

        try {
            ServiceContext.getInstance().getReservationService().createReservation(userId, bookId);
            ConsolePrinter.printSuccess("Book successfully reserved! Pick it up within 3 days.");
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to place reservation: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void viewMyReservations() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("MY ACTIVE RESERVATIONS");
        long userId = ApplicationUI.getCurrentSession().getUser().getId();

        try {
            List<Reservation> list = ServiceContext.getInstance().getReservationService().getReservationsByUserId(userId);
            List<String> headers = List.of("Hold ID", "Book Title", "Hold Date", "Expiry Date", "Status");
            List<List<String>> rows = new ArrayList<>();
            for (Reservation r : list) {
                rows.add(List.of(
                        String.valueOf(r.getId()),
                        r.getBook().getTitle(),
                        r.getReservationDate().toString(),
                        r.getExpiryDate().toString(),
                        r.getStatus().name()
                ));
            }
            TableRenderer.renderTable(headers, rows);
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to load reservations: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void cancelReservation() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("CANCEL RESERVATION");
        long resId = InputReader.readInt("Enter Reservation Hold ID to cancel: ");

        try {
            ServiceContext.getInstance().getReservationService().cancelReservation(resId);
            ConsolePrinter.printSuccess("Reservation cancelled successfully.");
        } catch (Exception e) {
            ConsolePrinter.printError("Cancellation failed: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void renderLoansTable(List<BorrowTransaction> loans) {
        List<String> headers = List.of("TX ID", "Book Title", "Check-out Date", "Due Date", "Renewals", "Status");
        List<List<String>> rows = new ArrayList<>();
        for (BorrowTransaction t : loans) {
            rows.add(List.of(
                    String.valueOf(t.getId()),
                    t.getBook().getTitle(),
                    t.getBorrowDate().toString(),
                    t.getDueDate().toString(),
                    String.valueOf(t.getRenewalCount()),
                    t.getStatus().name()
            ));
        }
        TableRenderer.renderTable(headers, rows);
    }
}
