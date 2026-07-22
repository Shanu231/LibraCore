package com.libracore.validation.test;

import com.libracore.exception.ValidationException;
import com.libracore.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests validating input format restrictions.
 */
class ValidatorTest {

    @Test
    void testValidateIsbn_Success() {
        assertThatCode(() -> Validator.validateIsbn("978-0134494166")).doesNotThrowAnyException();
        assertThatCode(() -> Validator.validateIsbn("0134494166")).doesNotThrowAnyException();
        assertThatCode(() -> Validator.validateIsbn("0306406152")).doesNotThrowAnyException();
        assertThatCode(() -> Validator.validateIsbn("0-306-40615-2")).doesNotThrowAnyException();
    }

    @Test
    void testValidateIsbn_Failure() {
        assertThatThrownBy(() -> Validator.validateIsbn(null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Validator.validateIsbn("   "))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Validator.validateIsbn("12345"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Validator.validateIsbn("978-0134494166A"))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void testValidateEmail_Success() {
        assertThatCode(() -> Validator.validateEmail("student@libracore.com")).doesNotThrowAnyException();
        assertThatCode(() -> Validator.validateEmail("john.doe_123@sub.domain.org")).doesNotThrowAnyException();
    }

    @Test
    void testValidateEmail_Failure() {
        assertThatThrownBy(() -> Validator.validateEmail(null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Validator.validateEmail("invalid-email"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Validator.validateEmail("john@"))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void testValidateUsername_Success() {
        assertThatCode(() -> Validator.validateUsername("librarian_01")).doesNotThrowAnyException();
        assertThatCode(() -> Validator.validateUsername("student123")).doesNotThrowAnyException();
    }

    @Test
    void testValidateUsername_Failure() {
        assertThatThrownBy(() -> Validator.validateUsername(null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Validator.validateUsername("ab")) // too short
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Validator.validateUsername("username_exceeding_character_length_limits_thirty")) // too long
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Validator.validateUsername("user name")) // spaces not allowed
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void testValidatePasswordStrength_Success() {
        assertThatCode(() -> Validator.validatePasswordStrength("SecureP@ss123")).doesNotThrowAnyException();
    }

    @Test
    void testValidatePasswordStrength_Failure() {
        assertThatThrownBy(() -> Validator.validatePasswordStrength(null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Validator.validatePasswordStrength("weak")) // too short
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Validator.validatePasswordStrength("NoSpecialChar123")) // missing symbol
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Validator.validatePasswordStrength("no_digits_or_caps")) // missing caps & digits
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void testValidateRange_Success() {
        assertThatCode(() -> Validator.validateRange(5, 1, 10, "Rating")).doesNotThrowAnyException();
        assertThatCode(() -> Validator.validateRange(1, 1, 10, "Rating")).doesNotThrowAnyException();
        assertThatCode(() -> Validator.validateRange(10, 1, 10, "Rating")).doesNotThrowAnyException();
    }

    @Test
    void testValidateRange_Failure() {
        assertThatThrownBy(() -> Validator.validateRange(0, 1, 10, "Rating"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Validator.validateRange(11, 1, 10, "Rating"))
                .isInstanceOf(ValidationException.class);
    }
}
