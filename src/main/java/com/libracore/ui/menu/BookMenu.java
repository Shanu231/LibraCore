package com.libracore.ui.menu;

import com.libracore.model.Book;
import com.libracore.model.Category;
import com.libracore.model.Role;
import com.libracore.ui.ApplicationUI;
import com.libracore.ui.ServiceContext;
import com.libracore.ui.console.ConsolePrinter;
import com.libracore.ui.console.InputReader;
import com.libracore.ui.console.TableRenderer;
import com.libracore.ui.navigation.ApplicationNavigator;
import com.libracore.ui.navigation.Screen;

import java.util.ArrayList;
import java.util.List;

/**
 * CLI interface for managing books catalog, dynamic search filters, and inventory counts.
 */
public final class BookMenu implements Screen {

    @Override
    public void show() {
        Role role = ApplicationUI.getCurrentSession().getUser().getRole();
        List<MenuOption> options = new ArrayList<>();
        
        // Dynamic options depending on privilege
        options.add(new MenuOption("Search and View Books", this::searchBooks));
        
        if (role == Role.ADMIN || role == Role.LIBRARIAN) {
            options.add(new MenuOption("Add New Book Entry", this::addBook));
            options.add(new MenuOption("Update Book Details", this::updateBook));
            options.add(new MenuOption("Adjust Inventory Copies", this::adjustInventory));
        }
        if (role == Role.ADMIN) {
            options.add(new MenuOption("Remove Book from Catalog", this::deleteBook));
        }
        
        options.add(new MenuOption("Back to Dashboard", () -> ApplicationNavigator.getInstance().goBack()));

        MenuRenderer.renderMenu("BOOK MANAGEMENT", options);
    }

    private void searchBooks() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("SEARCH BOOK CATALOG");
        String query = InputReader.readString("Enter keyword (Title/Author/ISBN) or 'all' for complete catalog: ");
        if ("all".equalsIgnoreCase(query)) {
            query = "";
        }
        
        String category = InputReader.readString("Filter by Category Name (or press Enter for all): ");
        if (category.trim().isEmpty()) {
            category = null;
        }

        try {
            List<Book> list = ServiceContext.getInstance().getBookService()
                    .searchBooks(query, category, 1, 100, "title", "ASC");

            List<String> headers = List.of("ID", "ISBN", "Title", "Author", "Category", "Total Copies", "Available");
            List<List<String>> rows = new ArrayList<>();
            for (Book b : list) {
                rows.add(List.of(
                        String.valueOf(b.getId()),
                        b.getIsbn(),
                        b.getTitle(),
                        b.getAuthor(),
                        b.getCategory().getName(),
                        String.valueOf(b.getTotalCopies()),
                        String.valueOf(b.getAvailableCopies())
                ));
            }

            TableRenderer.renderTable(headers, rows);
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to fetch search records: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show(); // Recursive call is safe as it re-displays menu
    }

    private void addBook() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("ADD NEW BOOK");

        try {
            String title = InputReader.readString("Title: ");
            String isbn = InputReader.readString("ISBN: ");
            String author = InputReader.readString("Author: ");
            String publisher = InputReader.readString("Publisher: ");
            int year = InputReader.readInt("Publication Year: ");
            int copies = InputReader.readInt("Total Copies: ", 1, 1000);
            
            String catName = InputReader.readString("Category Name: ");
            Category category = ServiceContext.getInstance().getCategoryService().getCategoryByName(catName);

            Book book = new Book.Builder()
                    .title(title)
                    .isbn(isbn)
                    .author(author)
                    .publisher(publisher)
                    .publicationYear(year)
                    .totalCopies(copies)
                    .availableCopies(copies)
                    .category(category)
                    .build();

            ServiceContext.getInstance().getBookService().addBook(book);
            ConsolePrinter.printSuccess("Book successfully registered to catalog!");
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to register book: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void updateBook() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("UPDATE BOOK DETAILS");
        long id = InputReader.readInt("Enter Book ID to update: ");

        try {
            Book existing = ServiceContext.getInstance().getBookService().getBookById(id);
            System.out.println("Updating Book: " + existing.getTitle());
            
            String title = InputReader.readString("New Title (or press Enter to skip): ");
            if (title.trim().isEmpty()) {
                title = existing.getTitle();
            }

            String isbn = InputReader.readString("New ISBN (or press Enter to skip): ");
            if (isbn.trim().isEmpty()) {
                isbn = existing.getIsbn();
            }

            String author = InputReader.readString("New Author (or press Enter to skip): ");
            if (author.trim().isEmpty()) {
                author = existing.getAuthor();
            }

            Book updated = new Book.Builder()
                    .id(existing.getId())
                    .title(title)
                    .isbn(isbn)
                    .author(author)
                    .publisher(existing.getPublisher())
                    .publicationYear(existing.getPublicationYear())
                    .totalCopies(existing.getTotalCopies())
                    .availableCopies(existing.getAvailableCopies())
                    .category(existing.getCategory())
                    .createdAt(existing.getCreatedAt())
                    .build();

            ServiceContext.getInstance().getBookService().updateBook(updated);
            ConsolePrinter.printSuccess("Book details updated successfully.");
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to update book: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void adjustInventory() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("ADJUST BOOK STOCK INVENTORY");
        long id = InputReader.readInt("Enter Book ID: ");
        int copies = InputReader.readInt("Enter new Total Copies count: ", 0, 1000);

        try {
            ServiceContext.getInstance().getBookService().updateInventory(id, copies);
            ConsolePrinter.printSuccess("Stock inventory count updated successfully!");
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to adjust inventory: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void deleteBook() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("REMOVE BOOK FROM CATALOG");
        long id = InputReader.readInt("Enter Book ID: ");

        try {
            boolean confirm = InputReader.readBoolean("Are you sure you want to permanently delete this book entry?");
            if (confirm) {
                ServiceContext.getInstance().getBookService().deleteBook(id);
                ConsolePrinter.printSuccess("Book successfully removed from catalog.");
            } else {
                ConsolePrinter.printInfo("Deletion cancelled.");
            }
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to delete book: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }
}
