package com.libracore.security;

import org.mindrot.jbcrypt.BCrypt;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Cryptographic security utility wrapping password hashing, token generation,
 * and constant-time comparisons.
 */
public final class SecurityUtil {

    private static final SecureRandom secureRandom = new SecureRandom();

    private SecurityUtil() {
        // Prevent instantiation
    }

    /**
     * Hashes a raw password string using BCrypt with salt generation.
     *
     * @param password raw plain text password.
     * @return the secure BCrypt hash.
     */
    public static String hashPassword(String password) {
        if (password == null) {
            throw new IllegalArgumentException("Password cannot be null.");
        }
        return BCrypt.hashpw(password, BCrypt.gensalt(12)); // Work factor 12 for strong security
    }

    /**
     * Verifies a plain text password candidate against a saved hash.
     *
     * @param password raw plain text password candidate.
     * @param hashed existing BCrypt hash.
     * @return true if matches, false otherwise.
     */
    public static boolean checkPassword(String password, String hashed) {
        if (password == null || hashed == null) {
            return false;
        }
        try {
            return BCrypt.checkpw(password, hashed);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Generates a cryptographically secure random token (encoded in Base64).
     *
     * @return a secure random token.
     */
    public static String generateSecureToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * Generates a cryptographically secure random salt byte array.
     *
     * @return a 16-byte secure random salt.
     */
    public static byte[] generateRandomSalt() {
        byte[] salt = new byte[16];
        secureRandom.nextBytes(salt);
        return salt;
    }

    /**
     * Performs a constant-time comparison of two strings to prevent timing attacks.
     *
     * @param a first string candidate.
     * @param b second string candidate.
     * @return true if string bytes are identical, false otherwise.
     */
    public static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        byte[] aBytes = a.getBytes();
        byte[] bBytes = b.getBytes();
        
        if (aBytes.length != bBytes.length) {
            return false;
        }
        
        return MessageDigest.isEqual(aBytes, bBytes);
    }
}
