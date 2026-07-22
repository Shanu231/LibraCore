package com.libracore.security;

/**
 * Enterprise security constants containing configurations for lockout limits,
 * session timeouts, and remember-me expiration lengths.
 */
public final class SecurityConstants {

    private SecurityConstants() {
        // Prevent instantiation
    }

    public static final int MAX_FAILED_ATTEMPTS = 5;
    
    public static final long LOCKOUT_DURATION_MINUTES = 30;

    public static final long SESSION_TIMEOUT_MINUTES = 15;

    public static final long REMEMBER_ME_EXPIRY_DAYS = 30;
}
