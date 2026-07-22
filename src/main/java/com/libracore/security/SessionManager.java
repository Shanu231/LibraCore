package com.libracore.security;

import com.libracore.model.User;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe Singleton session registry managing authenticated sessions.
 */
public final class SessionManager {

    private static final Logger logger = LogManager.getLogger(SessionManager.class);
    private final Map<String, Session> activeSessions = new ConcurrentHashMap<>();

    private SessionManager() {
        // Prevent instantiation
    }

    private static class Holder {
        private static final SessionManager INSTANCE = new SessionManager();
    }

    /**
     * Retrieves the Singleton SessionManager instance.
     *
     * @return the SessionManager.
     */
    public static SessionManager getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * Registers a new session for an authenticated user.
     *
     * @param user authenticated user object.
     * @return the generated Session.
     */
    public Session createSession(User user) {
        String token = SecurityUtil.generateSecureToken();
        Session session = new Session(token, user);
        activeSessions.put(token, session);
        logger.info("Created active session ID for user: {}", user.getUsername());
        return session;
    }

    /**
     * Invalidates and deletes a session.
     *
     * @param sessionId the session identifier to destroy.
     */
    public void invalidateSession(String sessionId) {
        if (sessionId != null) {
            Session removed = activeSessions.remove(sessionId);
            if (removed != null) {
                logger.info("Session ID invalidated for user: {}", removed.getUser().getUsername());
            }
        }
    }

    /**
     * Resolves a session and updates its last activity timestamp if valid.
     * If expired, destroys it and returns null.
     *
     * @param sessionId the target session ID.
     * @return the active Session, or null if invalid/expired.
     */
    public Session getSession(String sessionId) {
        if (sessionId == null) {
            return null;
        }

        Session session = activeSessions.get(sessionId);
        if (session == null) {
            return null;
        }

        if (session.isExpired(SecurityConstants.SESSION_TIMEOUT_MINUTES)) {
            logger.warn("Session ID has timed out. Evicting session from manager cache.");
            invalidateSession(sessionId);
            return null;
        }

        session.updateActivity(); // Slide the window
        return session;
    }

    /**
     * Validates if a session exists and is active.
     *
     * @param sessionId target session ID.
     * @return true if valid, false otherwise.
     */
    public boolean validateSession(String sessionId) {
        return getSession(sessionId) != null;
    }

    /**
     * Clears all inactive, expired sessions from the registry cache.
     */
    public void cleanExpiredSessions() {
        logger.debug("Starting sweep of expired sessions...");
        activeSessions.forEach((token, session) -> {
            if (session.isExpired(SecurityConstants.SESSION_TIMEOUT_MINUTES)) {
                logger.info("Evicting expired session belonging to user: {}", session.getUser().getUsername());
                invalidateSession(token);
            }
        });
    }

    /**
     * Gets the count of currently active sessions.
     *
     * @return count of active sessions.
     */
    public int getActiveSessionsCount() {
        return activeSessions.size();
    }
}
