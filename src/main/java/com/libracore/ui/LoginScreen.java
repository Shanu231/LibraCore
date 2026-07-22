package com.libracore.ui;

import com.libracore.exception.AuthenticationException;
import com.libracore.security.Session;
import com.libracore.ui.console.BannerPrinter;
import com.libracore.ui.console.ConsolePrinter;
import com.libracore.ui.console.InputReader;
import com.libracore.ui.console.LoadingAnimation;
import com.libracore.ui.menu.AdminMenu;
import com.libracore.ui.menu.LibrarianMenu;
import com.libracore.ui.menu.StudentMenu;
import com.libracore.ui.navigation.ApplicationNavigator;
import com.libracore.ui.navigation.Screen;

/**
 * Screen displaying the user registration welcome panel and collecting login credentials.
 */
public final class LoginScreen implements Screen {

    @Override
    public void show() {
        while (true) {
            ConsolePrinter.clearScreen();
            BannerPrinter.printWelcomeBanner();
            
            System.out.println("  ====== Please Sign In ======");
            String username = InputReader.readString("  Username: ");
            String password = InputReader.readPassword("  Password: ");

            LoadingAnimation.showSpinner("  Authenticating...", 800);

            try {
                Session session = ServiceContext.getInstance()
                        .getAuthenticationService()
                        .login(username, password);

                ApplicationUI.setCurrentSession(session);
                ConsolePrinter.printSuccess("Login successful!");
                try {
                    Thread.sleep(500);
                } catch (InterruptedException ignored) {}

                // Route based on user role
                routeSession(session);
                break; // Break the login loop once successfully routed
            } catch (AuthenticationException e) {
                ConsolePrinter.printError(e.getMessage());
                System.out.println("\nPress Enter to try again...");
                InputReader.readString("");
            }
        }
    }

    private void routeSession(Session session) {
        switch (session.getUser().getRole()) {
            case ADMIN -> ApplicationNavigator.getInstance().resetTo(new AdminMenu());
            case LIBRARIAN -> ApplicationNavigator.getInstance().resetTo(new LibrarianMenu());
            case STUDENT -> ApplicationNavigator.getInstance().resetTo(new StudentMenu());
        }
    }
}
