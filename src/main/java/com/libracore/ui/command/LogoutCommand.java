package com.libracore.ui.command;

import com.libracore.ui.ApplicationUI;
import com.libracore.ui.LoginScreen;
import com.libracore.ui.ServiceContext;
import com.libracore.ui.navigation.ApplicationNavigator;

/**
 * Command implementation that invalidates the current session and routes the user
 * back to the Login Screen.
 */
public final class LogoutCommand implements Command {

    @Override
    public void execute() {
        if (ApplicationUI.getCurrentSession() != null) {
            String sessionId = ApplicationUI.getCurrentSession().getSessionId();
            ServiceContext.getInstance().getAuthenticationService().logout(sessionId);
            ApplicationUI.setCurrentSession(null);
        }
        ApplicationNavigator.getInstance().resetTo(new LoginScreen());
    }
}
