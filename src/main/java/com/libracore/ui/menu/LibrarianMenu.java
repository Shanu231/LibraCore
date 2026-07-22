package com.libracore.ui.menu;

import com.libracore.ui.command.LogoutCommand;
import com.libracore.ui.navigation.ApplicationNavigator;
import com.libracore.ui.navigation.Screen;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders the librarian control CLI dashboard and coordinates navigation submenus.
 */
public final class LibrarianMenu implements Screen {

    @Override
    public void show() {
        List<MenuOption> options = new ArrayList<>();
        options.add(new MenuOption("Book Search Console", 
                () -> ApplicationNavigator.getInstance().navigateTo(new BookMenu())));
        options.add(new MenuOption("Fulfill Borrow Checkout", 
                () -> ApplicationNavigator.getInstance().navigateTo(new BorrowMenu())));
        options.add(new MenuOption("Manage Reservation Holds", 
                () -> ApplicationNavigator.getInstance().navigateTo(new ReportMenu())));
        options.add(new MenuOption("Logout Session", new LogoutCommand()));

        MenuRenderer.renderMenu("LIBRARIAN CONTROL PANEL", options);
    }
}
