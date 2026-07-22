package com.libracore.ui;

import com.libracore.database.DatabaseInitializer;
import com.libracore.security.Session;
import com.libracore.ui.navigation.ApplicationNavigator;

/**
 * Orchestrates global application lifecycle states, sessions, and catalog initializations.
 */
public final class ApplicationUI {

    private static Session currentSession;

    /**
     * Retrieves the current active user session.
     *
     * @return current Session, or null if unauthenticated.
     */
    public static Session getCurrentSession() {
        return currentSession;
    }

    /**
     * Sets the current active user session.
     *
     * @param session active Session object.
     */
    public static void setCurrentSession(Session session) {
        currentSession = session;
    }

    /**
     * Initializes resource pools, executes database schema health validations,
     * and displays the login screen.
     */
    public void start() {
        // Initialize database catalog files and seed values
        DatabaseInitializer.initialize();

        // Bootstraps navigator stack and starts login workflow
        ApplicationNavigator.getInstance().resetTo(new LoginScreen());
    }
}
