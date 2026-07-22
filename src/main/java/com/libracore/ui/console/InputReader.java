package com.libracore.ui.console;

import com.libracore.ui.util.ConsoleColors;

import java.io.Console;
import java.util.Scanner;

/**
 * Handles keyboard scanner input streams, parses integers/strings, and secures password reads
 * without terminal echo if supported by the OS environment.
 */
public final class InputReader {

    private static final Scanner scanner = new Scanner(System.in);

    private InputReader() {
        // Prevent instantiation
    }

    /**
     * Prints a prompt and reads a non-empty string.
     *
     * @param prompt query message.
     * @return the entered non-empty string.
     */
    public static String readString(String prompt) {
        while (true) {
            System.out.print(ConsoleColors.WHITE + prompt + ConsoleColors.CYAN);
            String line = scanner.nextLine();
            System.out.print(ConsoleColors.RESET);
            if (line != null && !line.trim().isEmpty()) {
                return line.trim();
            }
            ConsolePrinter.printError("Input cannot be empty. Please enter a valid value.");
        }
    }

    /**
     * Reads a password securely without echoing characters to the terminal if Console is available.
     * Otherwise, falls back to plain scanner read.
     *
     * @param prompt security prompt string.
     * @return the password input string.
     */
    public static String readPassword(String prompt) {
        Console console = System.console();
        if (console != null) {
            System.out.print(ConsoleColors.WHITE + prompt + ConsoleColors.CYAN);
            char[] chars = console.readPassword();
            System.out.print(ConsoleColors.RESET);
            if (chars != null && chars.length > 0) {
                return new String(chars);
            }
            ConsolePrinter.printError("Password cannot be empty.");
            return readPassword(prompt);
        } else {
            // Fallback for IDE runners or redirected console environments
            return readString(prompt);
        }
    }

    /**
     * Parses a valid integer from input.
     *
     * @param prompt query message.
     * @return the entered integer value.
     */
    public static int readInt(String prompt) {
        while (true) {
            String input = readString(prompt);
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                ConsolePrinter.printError("Invalid format. Please enter a valid integer number.");
            }
        }
    }

    /**
     * Parses an integer constrained within a numeric range.
     *
     * @param prompt query message.
     * @param min minimum constraint value.
     * @param max maximum constraint value.
     * @return the resolved integer.
     */
    public static int readInt(String prompt, int min, int max) {
        while (true) {
            int value = readInt(prompt);
            if (value >= min && value <= max) {
                return value;
            }
            ConsolePrinter.printError(String.format("Input out of range. Choose a value between %d and %d.", min, max));
        }
    }

    /**
     * Reads confirmation yes/no choice.
     *
     * @param prompt query message.
     * @return true if yes/y entered, false if no/n.
     */
    public static boolean readBoolean(String prompt) {
        while (true) {
            String input = readString(prompt + " (y/n): ").toLowerCase();
            if (input.equals("y") || input.equals("yes")) {
                return true;
            }
            if (input.equals("n") || input.equals("no")) {
                return false;
            }
            ConsolePrinter.printError("Invalid choice. Please enter 'y' for Yes or 'n' for No.");
        }
    }
}
