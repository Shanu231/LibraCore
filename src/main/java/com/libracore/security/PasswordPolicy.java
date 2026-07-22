package com.libracore.security;

import com.libracore.exception.ValidationException;

/**
 * Enforces enterprise-grade password complexity rules.
 */
public final class PasswordPolicy {

    private PasswordPolicy() {
        // Prevent instantiation
    }

    /**
     * Enforces strength checks on a password candidate.
     *
     * @param password the password candidate to validate.
     * @throws ValidationException if the password violates policy criteria.
     */
    public static void validate(String password) {
        if (password == null || password.trim().isEmpty()) {
            throw new ValidationException("Password cannot be null or empty.");
        }

        if (password.length() < 8) {
            throw new ValidationException("Password must be at least 8 characters long.");
        }

        if (password.contains(" ")) {
            throw new ValidationException("Password cannot contain any spaces.");
        }

        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;

        String specialChars = "!@#$%^&*()-_=+[]{}|;:',.<>/?~`";

        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isUpperCase(c)) {
                hasUpper = true;
            } else if (Character.isLowerCase(c)) {
                hasLower = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            } else if (specialChars.indexOf(c) >= 0) {
                hasSpecial = true;
            }
        }

        if (!hasUpper) {
            throw new ValidationException("Password must contain at least one uppercase letter.");
        }
        if (!hasLower) {
            throw new ValidationException("Password must contain at least one lowercase letter.");
        }
        if (!hasDigit) {
            throw new ValidationException("Password must contain at least one numeric digit.");
        }
        if (!hasSpecial) {
            throw new ValidationException("Password must contain at least one special character.");
        }
    }
}
