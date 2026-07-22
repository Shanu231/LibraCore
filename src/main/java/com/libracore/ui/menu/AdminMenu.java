package com.libracore.ui.menu;

import com.libracore.ui.command.LogoutCommand;
import com.libracore.ui.dashboard.DashboardRenderer;
import com.libracore.ui.navigation.ApplicationNavigator;
import com.libracore.ui.navigation.Screen;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders the administrator CLI dashboard and coordinates navigation submenus.
 */
public final class AdminMenu implements Screen {

    @Override
    public void show() {
        // Render statistics panel
        DashboardRenderer.render();

        List<MenuOption> options = new ArrayList<>();
        options.add(new MenuOption("Catalog Management (Books)", 
                () -> ApplicationNavigator.getInstance().navigateTo(new BookMenu())));
        options.add(new MenuOption("Category Directory Management", 
                () -> ApplicationNavigator.getInstance().navigateTo(new CategoryMenu())));
        options.add(new MenuOption("User Registrations & Statuses", 
                () -> ApplicationNavigator.getInstance().navigateTo(new UserMenu())));
        options.add(new MenuOption("Borrowing & Return Counter", 
                () -> ApplicationNavigator.getInstance().navigateTo(new BorrowMenu())));
        options.add(new MenuOption("System Analytics Reports", 
                () -> ApplicationNavigator.getInstance().navigateTo(new ReportMenu())));
        options.add(new MenuOption("Logout Session", new LogoutCommand()));

        MenuRenderer.renderMenu("ADMIN PANEL CONTROL", options);
    }
}
