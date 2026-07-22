package com.libracore.security;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks failed authentication attempts and manages temporary account lockouts.
 */
public final class LoginAttemptService {

    private static final Logger logger = LogManager.getLogger(LoginAttemptService.class);

    private final Map<String, Integer> attemptsMap = new ConcurrentHashMap<>();
    private final Map<String, LocalDateTime> lockoutsMap = new ConcurrentHashMap<>();

    /**
     * Resets failed login counters for a username upon a successful login.
     *
     * @param username the target username.
     */
    public synchronized void loginSucceeded(String username) {
        if (username != null) {
            String key = username.trim().toLowerCase();
            attemptsMap.remove(key);
            lockoutsMap.remove(key);
        }
    }

    /**
     * Increments the failed login attempts counter for a username.
     * Locks the account if the maximum limit of failed attempts is reached.
     *
     * @param username the target username.
     */
    public synchronized void loginFailed(String username) {
        if (username == null) {
            return;
        }
        String key = username.trim().toLowerCase();
        int attempts = attemptsMap.merge(key, 1, Integer::sum);
        logger.warn("Failed login attempt #{} for user: {}", attempts, key);

        if (attempts >= SecurityConstants.MAX_FAILED_ATTEMPTS) {
            LocalDateTime lockExpiry = LocalDateTime.now().plusMinutes(SecurityConstants.LOCKOUT_DURATION_MINUTES);
            lockoutsMap.put(key, lockExpiry);
            logger.error("Account locked due to consecutive failures. Lock expiry: {}", lockExpiry);
        }
    }

    /**
     * Evaluates if a username's login action is currently blocked due to a lockout.
     * Automatically clears expired locks.
     *
     * @param username the target username.
     * @return true if the account is locked, false otherwise.
     */
    public synchronized boolean isBlocked(String username) {
        if (username == null) {
            return false;
        }
        String key = username.trim().toLowerCase();
        LocalDateTime lockExpiry = lockoutsMap.get(key);
        if (lockExpiry == null) {
            return false;
        }

        if (lockExpiry.isBefore(LocalDateTime.now())) {
            // Lock expired, reset attempts
            logger.info("Lockout period expired for user: {}. Unblocking account.", key);
            attemptsMap.remove(key);
            lockoutsMap.remove(key);
            return false;
        }

        return true;
    }

    /**
     * Gets the lockout expiration timestamp for a blocked user.
     *
     * @param username target username.
     * @return the lockout expiration timestamp, or null if not locked.
     */
    public LocalDateTime getLockExpiryTime(String username) {
        if (username == null) {
            return null;
        }
        return lockoutsMap.get(username.trim().toLowerCase());
    }
}
