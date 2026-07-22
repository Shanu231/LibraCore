package com.libracore.ui.menu;

import com.libracore.model.User;
import com.libracore.ui.ServiceContext;
import com.libracore.ui.console.ConsolePrinter;
import com.libracore.ui.console.InputReader;
import com.libracore.ui.console.TableRenderer;
import com.libracore.ui.navigation.ApplicationNavigator;
import com.libracore.ui.navigation.Screen;

import java.util.ArrayList;
import java.util.List;

/**
 * CLI interface for managing user registrations, details lookups, and account statuses.
 */
public final class UserMenu implements Screen {

    @Override
    public void show() {
        List<MenuOption> options = new ArrayList<>();
        options.add(new MenuOption("List All Accounts", this::listUsers));
        options.add(new MenuOption("Register Librarian Account", this::registerLibrarian));
        options.add(new MenuOption("Register Student Account", this::registerStudent));
        options.add(new MenuOption("Suspend User Account", this::suspendAccount));
        options.add(new MenuOption("Restore User Account (Activate)", this::activateAccount));
        options.add(new MenuOption("Back to Dashboard", () -> ApplicationNavigator.getInstance().goBack()));

        MenuRenderer.renderMenu("USER ACCOUNTS DIRECTORY", options);
    }

    private void listUsers() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("USER ACCOUNTS");

        try {
            List<User> list = ServiceContext.getInstance().getUserService().getAllUsers();
            List<String> headers = List.of("ID", "Username", "Full Name", "Email Address", "Role Privilege", "Status");
            List<List<String>> rows = new ArrayList<>();
            for (User u : list) {
                rows.add(List.of(
                        String.valueOf(u.getId()),
                        u.getUsername(),
                        u.getFullName(),
                        u.getEmail(),
                        u.getRole().name(),
                        u.getStatus()
                ));
            }
            TableRenderer.renderTable(headers, rows);
        } catch (Exception e) {
            ConsolePrinter.printError("Failed to fetch user accounts: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void registerLibrarian() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("REGISTER NEW LIBRARIAN");
        String name = InputReader.readString("Full Name: ");
        String username = InputReader.readString("Username: ");
        String email = InputReader.readString("Email Address: ");
        String password = InputReader.readPassword("Password: ");

        try {
            ServiceContext.getInstance().getUserService().registerLibrarian(name, username, email, password);
            ConsolePrinter.printSuccess("Librarian registered successfully!");
        } catch (Exception e) {
            ConsolePrinter.printError("Registration failed: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void registerStudent() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("REGISTER NEW STUDENT");
        String name = InputReader.readString("Full Name: ");
        String username = InputReader.readString("Username: ");
        String email = InputReader.readString("Email Address: ");
        String password = InputReader.readPassword("Password: ");

        try {
            ServiceContext.getInstance().getUserService().registerStudent(name, username, email, password);
            ConsolePrinter.printSuccess("Student registered successfully!");
        } catch (Exception e) {
            ConsolePrinter.printError("Registration failed: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void suspendAccount() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("SUSPEND USER ACCOUNT");
        long userId = InputReader.readInt("Enter User ID to suspend: ");

        try {
            ServiceContext.getInstance().getUserService().suspendUser(userId);
            ConsolePrinter.printSuccess("Account suspended successfully.");
        } catch (Exception e) {
            ConsolePrinter.printError("Operation failed: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }

    private void activateAccount() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("RESTORE USER ACCOUNT (ACTIVATE)");
        long userId = InputReader.readInt("Enter User ID to activate: ");

        try {
            ServiceContext.getInstance().getUserService().activateUser(userId);
            ConsolePrinter.printSuccess("Account status restored to active successfully.");
        } catch (Exception e) {
            ConsolePrinter.printError("Operation failed: " + e.getMessage());
        }

        System.out.println("\nPress Enter to return...");
        InputReader.readString("");
        show();
    }
}
