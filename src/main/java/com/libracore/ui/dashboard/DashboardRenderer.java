package com.libracore.ui.dashboard;

import com.libracore.ui.ServiceContext;
import com.libracore.ui.console.ConsolePrinter;
import com.libracore.ui.util.ConsoleColors;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Aggregates and renders real-time dashboard data grids.
 */
public final class DashboardRenderer {

    private DashboardRenderer() {
        // Prevent instantiation
    }

    /**
     * Queries report services and renders a formatted grid of library statistics.
     */
    public static void render() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printDoubleLine();
        System.out.println(ConsoleColors.CYAN + "║                   L I B R A C O R E   D A S H B O A R D                     ║" + ConsoleColors.RESET);
        ConsolePrinter.printSingleLine();

        try {
            Map<String, Object> stats = ServiceContext.getInstance().getReportService().getDashboardStatistics();

            long totalBooks = (Long) stats.getOrDefault("totalBooks", 0L);
            long totalUsers = (Long) stats.getOrDefault("totalUsers", 0L);
            long activeLoans = (Long) stats.getOrDefault("activeLoans", 0L);
            BigDecimal totalFinesCollected = (BigDecimal) stats.getOrDefault("totalFinesCollected", BigDecimal.ZERO);
            BigDecimal outstandingFines = (BigDecimal) stats.getOrDefault("outstandingFines", BigDecimal.ZERO);

            // Render stats grid layout
            System.out.println(ConsoleColors.WHITE + "  ┌──────────────────────────────────────┬──────────────────────────────────────┐");
            System.out.printf("  │  TOTAL BOOKS     : %-17s │  TOTAL USERS     : %-17s │%n", 
                    ConsoleColors.CYAN + totalBooks + ConsoleColors.WHITE, ConsoleColors.CYAN + totalUsers + ConsoleColors.WHITE);
            System.out.println("  ├──────────────────────────────────────┼──────────────────────────────────────┤");
            System.out.printf("  │  ACTIVE LOANS    : %-17s │  FINES COLLECTED : %-17s │%n", 
                    ConsoleColors.CYAN + activeLoans + ConsoleColors.WHITE, ConsoleColors.CYAN + "$" + totalFinesCollected + ConsoleColors.WHITE);
            System.out.println("  ├──────────────────────────────────────┼──────────────────────────────────────┤");
            System.out.printf("  │  OUTSTANDING FINES: %-16s │  SYSTEM STATUS   : %-17s │%n", 
                    ConsoleColors.CYAN + "$" + outstandingFines + ConsoleColors.WHITE, ConsoleColors.GREEN + "ONLINE" + ConsoleColors.WHITE);
            System.out.println("  └──────────────────────────────────────┴──────────────────────────────────────┘" + ConsoleColors.RESET);

        } catch (Exception e) {
            ConsolePrinter.printError("Failed to fetch current dashboard statistics.");
        }
        ConsolePrinter.printDoubleLine();
    }
}
