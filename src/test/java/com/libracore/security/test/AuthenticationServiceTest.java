package com.libracore.security.test;

import com.libracore.dao.UserDAO;
import com.libracore.exception.AuthenticationException;
import com.libracore.model.Role;
import com.libracore.model.User;
import com.libracore.security.*;
import com.libracore.service.AuditService;
import com.libracore.test.TestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AuthenticationServiceImpl using Mockito.
 */
@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private UserDAO userDAO;

    @Mock
    private AuditService auditService;

    private LoginAttemptService loginAttemptService;
    private AuthenticationService authenticationService;

    @BeforeEach
    void setUp() {
        loginAttemptService = new LoginAttemptService();
        authenticationService = new AuthenticationServiceImpl(userDAO, loginAttemptService, auditService);
    }

    @Test
    void testLogin_Success() {
        User student = TestDataFactory.createStudent(1L, "johndoe");
        when(userDAO.findByUsername("johndoe")).thenReturn(Optional.of(student));

        Session session = authenticationService.login("johndoe", "Password123!");

        assertThat(session).isNotNull();
        assertThat(session.getUser().getUsername()).isEqualTo("johndoe");
        assertThat(loginAttemptService.isBlocked("johndoe")).isFalse();
        verify(auditService).log(eq(student), eq("SUCCESSFUL_LOGIN"), anyString());
    }

    @Test
    void testLogin_InvalidPassword_Failure() {
        User student = TestDataFactory.createStudent(1L, "johndoe");
        when(userDAO.findByUsername("johndoe")).thenReturn(Optional.of(student));

        assertThatThrownBy(() -> authenticationService.login("johndoe", "WrongPassword!"))
                .isInstanceOf(AuthenticationException.class)
                .hasMessageContaining("Invalid username or password");

        // Verify failure was registered in real tracker
        assertThat(loginAttemptService.isBlocked("johndoe")).isFalse();
    }

    @Test
    void testLogin_LockedAccount_Failure() {
        // Trigger 5 failed logins to lock out account
        for (int i = 0; i < 5; i++) {
            loginAttemptService.loginFailed("johndoe");
        }

        assertThat(loginAttemptService.isBlocked("johndoe")).isTrue();

        assertThatThrownBy(() -> authenticationService.login("johndoe", "Password123!"))
                .isInstanceOf(AuthenticationException.class)
                .hasMessageContaining("temporarily locked");

        verifyNoInteractions(userDAO);
    }

    @Test
    void testLogin_SuspendedUser_Failure() {
        User suspended = new User.Builder()
                .id(2L)
                .username("suspended")
                .passwordHash("$2a$12$LpytEw4JEqv3/q.wG8fQe.mR4W7FmXU/M06tVqZ4s1bVvW9W1eMSe")
                .email("suspended@student.com")
                .role(Role.STUDENT)
                .status("SUSPENDED")
                .build();

        when(userDAO.findByUsername("suspended")).thenReturn(Optional.of(suspended));

        assertThatThrownBy(() -> authenticationService.login("suspended", "Password123!"))
                .isInstanceOf(AuthenticationException.class)
                .hasMessageContaining("account is currently suspended");
    }

    @Test
    void testValidateSession_Invalid() {
        assertThatThrownBy(() -> authenticationService.validateSession("non-existent-token"))
                .isInstanceOf(AuthenticationException.class)
                .hasMessageContaining("Session is invalid or expired");
    }

    @Test
    void testLogout() {
        User student = TestDataFactory.createStudent(1L, "johndoe");
        when(userDAO.findByUsername("johndoe")).thenReturn(Optional.of(student));

        Session session = authenticationService.login("johndoe", "Password123!");
        String token = session.getSessionId();

        // Perform logout
        authenticationService.logout(token);

        // Verify session is no longer active
        assertThatThrownBy(() -> authenticationService.validateSession(token))
                .isInstanceOf(AuthenticationException.class);
    }
}
