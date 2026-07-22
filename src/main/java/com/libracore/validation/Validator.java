package com.libracore.validation;

import com.libracore.exception.ValidationException;
import java.util.regex.Pattern;

/**
 * Centralized validation service offering format checks for usernames, emails, passwords,
 * ISBN formats, and numeric inputs.
 */
public final class Validator {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{3,30}$");
    private static final Pattern PASSWORD_STRENGTH_PATTERN = 
            Pattern.compile("^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!])(?=\\S+$).{8,50}$");

    private Validator() {
        // Prevent instantiation
    }

    /**
     * Validates that a string parameter is not null or whitespace.
     *
     * @param value the string value.
     * @param fieldName description of the field.
     */
    public static void validateRequiredString(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException(fieldName + " cannot be null or empty.");
        }
    }

    /**
     * Validates ISBN format (ISBN-10 or ISBN-13).
     *
     * @param isbn the ISBN candidate string.
     */
    public static void validateIsbn(String isbn) {
        validateRequiredString(isbn, "ISBN");
        String cleaned = isbn.trim().replaceAll("[- ]", "");
        if (cleaned.length() != 10 && cleaned.length() != 13) {
            throw new ValidationException("ISBN must contain exactly 10 or 13 digits.");
        }
        for (int i = 0; i < cleaned.length(); i++) {
            char c = cleaned.charAt(i);
            // In ISBN-10, the last char can be 'X' or 'x'
            if (cleaned.length() == 10 && i == 9 && (c == 'X' || c == 'x')) {
                continue;
            }
            if (!Character.isDigit(c)) {
                throw new ValidationException("ISBN must consist of numeric characters only.");
            }
        }
    }

    /**
     * Validates syntax format of an email address.
     *
     * @param email the email address string.
     */
    public static void validateEmail(String email) {
        validateRequiredString(email, "Email");
        if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new ValidationException("Email address format is invalid.");
        }
    }

    /**
     * Validates username structure restrictions.
     *
     * @param username the username string.
     */
    public static void validateUsername(String username) {
        validateRequiredString(username, "Username");
        if (!USERNAME_PATTERN.matcher(username.trim()).matches()) {
            throw new ValidationException("Username must be between 3 and 30 alphanumeric characters (underscores allowed).");
        }
    }

    /**
     * Validates password complexity.
     *
     * @param password the password candidate string.
     */
    public static void validatePasswordStrength(String password) {
        validateRequiredString(password, "Password");
        if (!PASSWORD_STRENGTH_PATTERN.matcher(password).matches()) {
            throw new ValidationException(
                "Password must be 8-50 characters, contain at least one digit, " +
                "one lowercase letter, one uppercase letter, one special character, and no spaces."
            );
        }
    }

    /**
     * Validates integer within boundaries.
     *
     * @param value value to verify.
     * @param min lower boundary.
     * @param max upper boundary.
     * @param fieldName name of field for debugging.
     */
    public static void validateRange(int value, int min, int max, String fieldName) {
        if (value < min || value > max) {
            throw new ValidationException(String.format("%s must be between %d and %d.", fieldName, min, max));
        }
    }

    /**
     * Validates menu choice selection.
     *
     * @param choice the menu option chosen.
     * @param min minimum index.
     * @param max maximum index.
     */
    public static void validateMenuChoice(int choice, int min, int max) {
        if (choice < min || choice > max) {
            throw new ValidationException("Invalid option selected. Please choose a value from the menu range.");
        }
    }

    /**
     * Validates that a numeric ID is not null and is a positive value.
     *
     * @param id the identifier to validate.
     * @param fieldName description of the field.
     */
    public static void validateId(Long id, String fieldName) {
        if (id == null) {
            throw new ValidationException(fieldName + " cannot be null.");
        }
        if (id <= 0) {
            throw new ValidationException(fieldName + " must be a positive identifier.");
        }
    }
}
