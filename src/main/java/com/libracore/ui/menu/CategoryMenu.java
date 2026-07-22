package com.libracore.ui.menu;

import com.libracore.model.Category;
import com.libracore.ui.ServiceContext;
import com.libracore.ui.console.ConsolePrinter;
import com.libracore.ui.console.InputReader;
import com.libracore.ui.console.TableRenderer;
import com.libracore.ui.navigation.ApplicationNavigator;
import com.libracore.ui.navigation.Screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * CLI interface for Category configurations and count statistics.
 */
public final class CategoryMenu implements Screen {

    @Override
    public void show() {
        List<MenuOption> options = new ArrayList<>();
        options.add(new MenuOption("List All Categories", this::listCategories));
        options.add(new MenuOption("Create New Category", this::createCategory));
        options.add(new MenuOption("View Category Statistics", this::viewStats));
        options.add(new MenuOption("Back to Dashboard", () -> ApplicationNavigator.getInstance().goBack()));

        MenuRenderer.renderMenu("CATEGORY CONFIGURATIONS", options);
    }

    private void listCategories() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("CATEGORY DIRECTORY");

        try {
            List<Category> list = ServiceContext.getInstance().getCategoryService().getAllCategories();
            List<String> headers = List.of("ID", "Category Name", "Description Summary");
            List<List<String>> rows = new ArrayList<>();
            for (Category c : list) {
                rows.add(List.of(
                        String.valueOf(c.getId()),
                        c.getName(),
                        c.getDescription() != null ? c.getDescription() : "N/A"
                ));
            }
            TableRenderer.renderTable(headers, rows);
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to list categories: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void createCategory() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("CREATE CATEGORY");
        String name = InputReader.readString("Category Name: ");
        String description = InputReader.readString("Description: ");

        try {
            ServiceContext.getInstance().getCategoryService().createCategory(name, description);
            ConsolePrinter.printSuccess("Category registered successfully!");
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to save category: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void viewStats() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("GENRE STATISTICS (BOOK COUNTS)");

        try {
            Map<String, Integer> stats = ServiceContext.getInstance().getCategoryService().getCategoryStatistics();
            List<String> headers = List.of("Category Name", "Total Books Registered");
            List<List<String>> rows = new ArrayList<>();
            stats.forEach((name, count) -> rows.add(List.of(name, String.valueOf(count))));
            
            TableRenderer.renderTable(headers, rows);
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to load statistics: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }
}
