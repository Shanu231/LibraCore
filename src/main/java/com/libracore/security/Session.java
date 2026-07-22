package com.libracore.security;

import com.libracore.model.User;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Represents an active, authenticated user session.
 */
public final class Session {

    private final String sessionId;
    private final User user;
    private final LocalDateTime loginTime;
    private volatile LocalDateTime lastActivityTime;

    /**
     * Constructs a Session.
     *
     * @param sessionId unique session identifier.
     * @param user authenticated user.
     */
    public Session(String sessionId, User user) {
        this.sessionId = Objects.requireNonNull(sessionId, "Session ID must not be null.");
        this.user = Objects.requireNonNull(user, "User must not be null.");
        this.loginTime = LocalDateTime.now();
        this.lastActivityTime = this.loginTime;
    }

    public String getSessionId() {
        return sessionId;
    }

    public User getUser() {
        return user;
    }

    public LocalDateTime getLoginTime() {
        return loginTime;
    }

    public LocalDateTime getLastActivityTime() {
        return lastActivityTime;
    }

    /**
     * Updates the last activity timestamp to the current time.
     */
    public void updateActivity() {
        this.lastActivityTime = LocalDateTime.now();
    }

    /**
     * Evaluates if the session has timed out based on inactivity.
     *
     * @param timeoutMinutes maximum idle duration in minutes.
     * @return true if inactive duration exceeds timeoutMinutes, false otherwise.
     */
    public boolean isExpired(long timeoutMinutes) {
        return lastActivityTime.plusMinutes(timeoutMinutes).isBefore(LocalDateTime.now());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Session session = (Session) o;
        return Objects.equals(sessionId, session.sessionId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sessionId);
    }

    @Override
    public String toString() {
        return "Session{" +
                "sessionId='" + sessionId + '\'' +
                ", user=" + user.getUsername() +
                ", loginTime=" + loginTime +
                ", lastActivityTime=" + lastActivityTime +
                '}';
    }
}
