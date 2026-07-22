package com.libracore.security;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Enterprise token model for remember-me session persistency, aligning
 * with REST API compatibility patterns.
 */
public final class RememberMeToken {

    private final String username;
    private final String token;
    private final LocalDateTime expiryTime;

    /**
     * Constructs a RememberMeToken.
     *
     * @param username user owner username.
     * @param token secure token string.
     * @param expiryTime expiration timestamp.
     */
    public RememberMeToken(String username, String token, LocalDateTime expiryTime) {
        this.username = Objects.requireNonNull(username, "Username must not be null.");
        this.token = Objects.requireNonNull(token, "Token must not be null.");
        this.expiryTime = Objects.requireNonNull(expiryTime, "Expiry time must not be null.");
    }

    public String getUsername() {
        return username;
    }

    public String getToken() {
        return token;
    }

    public LocalDateTime getExpiryTime() {
        return expiryTime;
    }

    /**
     * Evaluates token validity status.
     *
     * @return true if token expiry has passed.
     */
    public boolean isExpired() {
        return expiryTime.isBefore(LocalDateTime.now());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RememberMeToken that = (RememberMeToken) o;
        return Objects.equals(username, that.username) &&
               Objects.equals(token, that.token);
    }

    @Override
    public int hashCode() {
        return Objects.hash(username, token);
    }

    @Override
    public String toString() {
        return "RememberMeToken{" +
                "username='" + username + '\'' +
                ", expiryTime=" + expiryTime +
                '}';
    }
}
