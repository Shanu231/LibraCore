package com.libracore.security;

import com.libracore.model.User;

/**
 * Service contract handling user login, logout, password policies, and security lockouts.
 */
public interface AuthenticationService {

    /**
     * Authenticates credentials and returns a new session.
     *
     * @param username user credential.
     * @param password raw plain text credential.
     * @return the active Session created.
     */
    Session login(String username, String password);

    /**
     * Log out a user session.
     *
     * @param sessionId the session identifier to destroy.
     */
    void logout(String sessionId);

    /**
     * Resolves the active user of a session.
     *
     * @param sessionId the target session ID.
     * @return the associated User.
     */
    User validateSession(String sessionId);

    /**
     * Updates user password after old credential check.
     *
     * @param sessionId the current active session.
     * @param oldPassword raw current password.
     * @param newPassword raw new password.
     */
    void changePassword(String sessionId, String oldPassword, String newPassword);

    /**
     * Administrative password override.
     *
     * @param adminSessionId executing admin session.
     * @param targetUsername user whose password is to be reset.
     * @param newPassword raw new password.
     */
    void resetPassword(String adminSessionId, String targetUsername, String newPassword);

    /**
     * Evaluates if username is temporarily locked out.
     *
     * @param username target username to evaluate.
     * @return true if locked, false otherwise.
     */
    boolean isUserLocked(String username);
}
