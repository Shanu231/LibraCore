package com.libracore.ui.console;

import com.libracore.ui.util.ConsoleColors;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders data grids inside console borders, adjusting column widths
 * and cell alignment dynamically.
 */
public final class TableRenderer {

    private TableRenderer() {
        // Prevent instantiation
    }

    /**
     * Renders a table in the console using unicode box-drawing borders.
     *
     * @param headers list of column header titles.
     * @param rows nested list representing rows and cells content.
     */
    public static void renderTable(List<String> headers, List<List<String>> rows) {
        if (headers == null || headers.isEmpty()) {
            System.out.println("[Empty table]");
            return;
        }

        // Calculate maximum width for each column (minimum width is length of header)
        int colsCount = headers.size();
        int[] colWidths = new int[colsCount];
        for (int i = 0; i < colsCount; i++) {
            colWidths[i] = headers.get(i).length();
        }

        if (rows != null) {
            for (List<String> row : rows) {
                for (int i = 0; i < Math.min(colsCount, row.size()); i++) {
                    String cell = row.get(i);
                    int cellLen = cell != null ? cell.length() : 0;
                    if (cellLen > colWidths[i]) {
                        colWidths[i] = cellLen;
                    }
                }
            }
        }

        // Restrict column width to a maximum limit to prevent wrap breaks
        for (int i = 0; i < colsCount; i++) {
            if (colWidths[i] > 40) {
                colWidths[i] = 40;
            }
        }

        // Render Top Border
        printHorizontalBorder(colWidths, "┌", "┬", "┐");

        // Render Headers
        System.out.print(ConsoleColors.CYAN + "│" + ConsoleColors.RESET);
        for (int i = 0; i < colsCount; i++) {
            String val = truncate(headers.get(i), colWidths[i]);
            System.out.print(ConsoleColors.BOLD + ConsoleColors.WHITE);
            System.out.printf(" %-" + colWidths[i] + "s ", val);
            System.out.print(ConsoleColors.RESET + ConsoleColors.CYAN + "│" + ConsoleColors.RESET);
        }
        System.out.println();

        // Render Header Separator
        printHorizontalBorder(colWidths, "├", "┼", "┤");

        // Render Rows
        if (rows == null || rows.isEmpty()) {
            System.out.print(ConsoleColors.CYAN + "│" + ConsoleColors.RESET);
            StringBuilder emptyCell = new StringBuilder(" No records found. ");
            int totalWidth = colsCount * 2 + (colsCount - 1); // accounts for spaces and separators
            for (int w : colWidths) {
                totalWidth += w;
            }
            while (emptyCell.length() < totalWidth) {
                emptyCell.append(" ");
            }
            System.out.print(ConsoleColors.YELLOW + emptyCell.toString() + ConsoleColors.RESET);
            System.out.println(ConsoleColors.CYAN + "│" + ConsoleColors.RESET);
        } else {
            for (List<String> row : rows) {
                System.out.print(ConsoleColors.CYAN + "│" + ConsoleColors.RESET);
                for (int i = 0; i < colsCount; i++) {
                    String rawCell = (i < row.size()) ? row.get(i) : "";
                    String val = truncate(rawCell != null ? rawCell : "", colWidths[i]);
                    // Numeric columns right-aligned, strings left-aligned
                    boolean isNumeric = isNumericVal(val);
                    String format = isNumeric ? " %" + colWidths[i] + "s " : " %-" + colWidths[i] + "s ";
                    System.out.printf(format, val);
                    System.out.print(ConsoleColors.CYAN + "│" + ConsoleColors.RESET);
                }
                System.out.println();
            }
        }

        // Render Bottom Border
        printHorizontalBorder(colWidths, "└", "┴", "┘");
    }

    private static void printHorizontalBorder(int[] colWidths, String left, String middle, String right) {
        System.out.print(ConsoleColors.CYAN + left);
        for (int i = 0; i < colWidths.length; i++) {
            for (int j = 0; j < colWidths[i] + 2; j++) {
                System.out.print("─");
            }
            if (i < colWidths.length - 1) {
                System.out.print(middle);
            }
        }
        System.out.println(right + ConsoleColors.RESET);
    }

    private static String truncate(String val, int max) {
        if (val.length() > max) {
            return val.substring(0, max - 3) + "...";
        }
        return val;
    }

    private static boolean isNumericVal(String val) {
        if (val == null || val.trim().isEmpty()) {
            return false;
        }
        String clean = val.trim().replaceAll("[$%,-]", "");
        try {
            Double.parseDouble(clean);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
