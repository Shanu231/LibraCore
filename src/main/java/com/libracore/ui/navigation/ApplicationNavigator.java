package com.libracore.ui.navigation;

import java.util.Stack;

/**
 * Controller class coordinating screen histories and navigation scopes.
 * Implemented as a Singleton.
 */
public final class ApplicationNavigator {

    private final Stack<Screen> screenHistory = new Stack<>();
    private Screen currentScreen;

    private ApplicationNavigator() {
        // Prevent instantiation
    }

    private static class Holder {
        private static final ApplicationNavigator INSTANCE = new ApplicationNavigator();
    }

    /**
     * Obtains the Singleton instance of the ApplicationNavigator.
     *
     * @return the ApplicationNavigator instance.
     */
    public static ApplicationNavigator getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * Navigates forward, saving the current view to the history stack.
     *
     * @param screen target screen to display.
     */
    public void navigateTo(Screen screen) {
        if (screen == null) {
            return;
        }
        if (currentScreen != null) {
            screenHistory.push(currentScreen);
        }
        currentScreen = screen;
        currentScreen.show();
    }

    /**
     * Replaces the current screen without preserving it in history.
     *
     * @param screen target screen to display.
     */
    public void replaceWith(Screen screen) {
        if (screen == null) {
            return;
        }
        currentScreen = screen;
        currentScreen.show();
    }

    /**
     * Returns backward to the parent screen in history.
     */
    public void goBack() {
        if (!screenHistory.isEmpty()) {
            currentScreen = screenHistory.pop();
            currentScreen.show();
        } else {
            System.out.println("Already at the root screen. Cannot go back.");
        }
    }

    /**
     * Clears navigation history, returning back to the login screen or application root.
     *
     * @param rootScreen the entry point view.
     */
    public void resetTo(Screen rootScreen) {
        screenHistory.clear();
        currentScreen = rootScreen;
        if (currentScreen != null) {
            currentScreen.show();
        }
    }

    /**
     * Retrieves the current screen visible to the user.
     *
     * @return active Screen.
     */
    public Screen getCurrentScreen() {
        return currentScreen;
    }

    /**
     * Evaluates if there are parent screens in the stack.
     *
     * @return true if stack has parent views.
     */
    public boolean canGoBack() {
        return !screenHistory.isEmpty();
    }
}
