package com.libracore.ui.menu;

import com.libracore.model.User;
import com.libracore.ui.ApplicationUI;
import com.libracore.ui.command.LogoutCommand;
import com.libracore.ui.console.ConsolePrinter;
import com.libracore.ui.console.InputReader;
import com.libracore.ui.navigation.ApplicationNavigator;
import com.libracore.ui.navigation.Screen;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders the student control CLI dashboard and coordinates navigation submenus.
 */
public final class StudentMenu implements Screen {

    @Override
    public void show() {
        List<MenuOption> options = new ArrayList<>();
        options.add(new MenuOption("Search Book Catalog", 
                () -> ApplicationNavigator.getInstance().navigateTo(new BookMenu())));
        options.add(new MenuOption("Borrow Loans & Reservations Panel", 
                () -> ApplicationNavigator.getInstance().navigateTo(new BorrowMenu())));
        options.add(new MenuOption("View My Profile", this::showUserProfile));
        options.add(new MenuOption("Logout Session", new LogoutCommand()));

        MenuRenderer.renderMenu("STUDENT DASHBOARD PANEL", options);
    }

    private void showUserProfile() {
        ConsolePrinter.clearScreen();
        ConsolePrinter.printHeader("MY USER PROFILE");
        User user = ApplicationUI.getCurrentSession().getUser();
        ConsolePrinter.printField("Full Name", user.getFullName());
        ConsolePrinter.printField("Username", user.getUsername());
        ConsolePrinter.printField("Email Address", user.getEmail());
        ConsolePrinter.printField("Access Privilege", user.getRole());
        ConsolePrinter.printField("Account Status", user.getStatus());
        ConsolePrinter.printField("Joined Date", user.getCreatedAt());
        ConsolePrinter.printDoubleLine();
        System.out.println("\nPress Enter to return to menu...");
        InputReader.readString("");
        ApplicationNavigator.getInstance().goBack();
    }
}
