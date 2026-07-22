package com.libracore.ui.console;

import com.libracore.ui.util.ConsoleColors;

/**
 * Centrally coordinates printing of themed console components, margins,
 * system warnings, and error messages.
 */
public final class ConsolePrinter {

    private ConsolePrinter() {
        // Prevent instantiation
    }

    /**
     * Clears the console terminal screen.
     */
    public static void clearScreen() {
        System.out.print("\033[H\033[2J");
        System.out.flush();
    }

    /**
     * Prints a double horizontal line divider.
     */
    public static void printDoubleLine() {
        System.out.println(ConsoleColors.CYAN + "════════════════════════════════════════════════════════════════════════════════" + ConsoleColors.RESET);
    }

    /**
     * Prints a single horizontal line divider.
     */
    public static void printSingleLine() {
        System.out.println(ConsoleColors.CYAN + "────────────────────────────────────────────────────────────────────────────────" + ConsoleColors.RESET);
    }

    /**
     * Prints a formatted screen header title.
     *
     * @param title screen header title string.
     */
    public static void printHeader(String title) {
        printDoubleLine();
        System.out.printf(ConsoleColors.BOLD + ConsoleColors.WHITE + "  %-76S  %n" + ConsoleColors.RESET, title);
        printSingleLine();
    }

    /**
     * Prints a warning notification banner.
     *
     * @param message warning context string.
     */
    public static void printWarning(String message) {
        System.out.println(ConsoleColors.YELLOW + ConsoleColors.BOLD + "[WARNING] " + ConsoleColors.RESET + ConsoleColors.YELLOW + message + ConsoleColors.RESET);
    }

    /**
     * Prints an error notification banner.
     *
     * @param message error context string.
     */
    public static void printError(String message) {
        System.out.println(ConsoleColors.RED + ConsoleColors.BOLD + "[ERROR] " + ConsoleColors.RESET + ConsoleColors.RED + message + ConsoleColors.RESET);
    }

    /**
     * Prints a successful action confirmation banner.
     *
     * @param message success context string.
     */
    public static void printSuccess(String message) {
        System.out.println(ConsoleColors.GREEN + ConsoleColors.BOLD + "[SUCCESS] " + ConsoleColors.RESET + ConsoleColors.GREEN + message + ConsoleColors.RESET);
    }

    /**
     * Prints general info statements.
     *
     * @param message info statement context.
     */
    public static void printInfo(String message) {
        System.out.println(ConsoleColors.CYAN + "[INFO] " + ConsoleColors.RESET + message);
    }

    /**
     * Prints a generic labeled data row.
     *
     * @param label row identifier.
     * @param value row data string.
     */
    public static void printField(String label, Object value) {
        System.out.printf(ConsoleColors.WHITE + "  %-25s : " + ConsoleColors.CYAN + "%s%n" + ConsoleColors.RESET, label, value != null ? value.toString() : "N/A");
    }
}
