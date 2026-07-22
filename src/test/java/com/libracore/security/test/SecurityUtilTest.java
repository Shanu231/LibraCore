package com.libracore.security.test;

import com.libracore.security.SecurityUtil;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests validating BCrypt hashing, secure tokens, and constant-time equality comparisons.
 */
class SecurityUtilTest {

    @Test
    void testPasswordHashing_Success() {
        String password = "SecretPassword123!";
        String hash = SecurityUtil.hashPassword(password);
        
        assertThat(hash).isNotNull().startsWith("$2a$");
        assertThat(SecurityUtil.checkPassword(password, hash)).isTrue();
        assertThat(SecurityUtil.checkPassword("WrongPassword", hash)).isFalse();
    }

    @Test
    void testPasswordHashing_NullInputs() {
        assertThat(SecurityUtil.checkPassword(null, "$2a$12$something")).isFalse();
        assertThat(SecurityUtil.checkPassword("password", null)).isFalse();
    }

    @Test
    void testGenerateSecureToken() {
        String token1 = SecurityUtil.generateSecureToken();
        String token2 = SecurityUtil.generateSecureToken();

        assertThat(token1).isNotNull().isNotEmpty();
        assertThat(token2).isNotNull().isNotEmpty();
        assertThat(token1).isNotEqualTo(token2);
    }

    @Test
    void testConstantTimeEquals() {
        String base = "SecureTokenValueXYZ";
        assertThat(SecurityUtil.constantTimeEquals(base, "SecureTokenValueXYZ")).isTrue();
        assertThat(SecurityUtil.constantTimeEquals(base, "WrongTokenXYZ")).isFalse();
        assertThat(SecurityUtil.constantTimeEquals(base, null)).isFalse();
        assertThat(SecurityUtil.constantTimeEquals(null, base)).isFalse();
    }
}
