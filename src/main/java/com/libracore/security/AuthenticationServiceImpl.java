package com.libracore.security;

import com.libracore.dao.UserDAO;
import com.libracore.exception.AuthenticationException;
import com.libracore.exception.BusinessRuleViolationException;
import com.libracore.exception.EntityNotFoundException;
import com.libracore.model.Role;
import com.libracore.model.User;
import com.libracore.service.AuditService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Objects;
import java.util.Optional;

/**
 * Implementation of AuthenticationService.
 */
public final class AuthenticationServiceImpl implements AuthenticationService {

    private static final Logger logger = LogManager.getLogger(AuthenticationServiceImpl.class);

    private final UserDAO userDAO;
    private final LoginAttemptService loginAttemptService;
    private final AuditService auditService;

    /**
     * Constructs AuthenticationServiceImpl.
     *
     * @param userDAO injected User DAO.
     * @param loginAttemptService injected Login Attempt Service.
     * @param auditService injected Audit Service.
     */
    public AuthenticationServiceImpl(UserDAO userDAO, LoginAttemptService loginAttemptService, AuditService auditService) {
        this.userDAO = Objects.requireNonNull(userDAO, "UserDAO must not be null.");
        this.loginAttemptService = Objects.requireNonNull(loginAttemptService, "LoginAttemptService must not be null.");
        this.auditService = Objects.requireNonNull(auditService, "AuditService must not be null.");
    }

    @Override
    public Session login(String username, String password) {
        logger.info("Authentication request: Login attempt for user: {}", username);

        if (username == null || password == null) {
            throw new AuthenticationException("Credentials must not be empty.");
        }

        // 1. Check lockout block
        if (loginAttemptService.isBlocked(username)) {
            logger.warn("Authentication rejected: Account is locked for user: {}", username);
            auditService.log(null, "ACCOUNT_LOCKED", "Locked login attempt for user: " + username);
            throw new AuthenticationException("Account is temporarily locked due to multiple failed login attempts. Try again in 30 minutes.");
        }

        // 2. Fetch user
        Optional<User> userOpt = userDAO.findByUsername(username.trim());
        if (!userOpt.isPresent()) {
            loginAttemptService.loginFailed(username);
            logger.warn("Authentication rejected: User not found: {}", username);
            throw new AuthenticationException("Invalid username or password."); // Generic error message
        }

        User user = userOpt.get();

        // 3. Verify user status
        if ("SUSPENDED".equalsIgnoreCase(user.getStatus())) {
            logger.warn("Authentication rejected: Account suspended for user: {}", username);
            throw new AuthenticationException("Access denied. Your account is currently suspended.");
        }

        // 4. Verify password hash
        if (!SecurityUtil.checkPassword(password, user.getPasswordHash())) {
            loginAttemptService.loginFailed(username);
            logger.warn("Authentication rejected: Password mismatch for user: {}", username);
            throw new AuthenticationException("Invalid username or password.");
        }

        // 5. Successful login
        loginAttemptService.loginSucceeded(username);
        Session session = SessionManager.getInstance().createSession(user);
        auditService.log(user, "SUCCESSFUL_LOGIN", "User logged in successfully.");
        logger.info("Authentication successful: Session ID generated for user: {}", username);
        return session;
    }

    @Override
    public void logout(String sessionId) {
        logger.info("Authentication request: Logout session ID: {}", sessionId);
        Session session = SessionManager.getInstance().getSession(sessionId);
        if (session != null) {
            User user = session.getUser();
            SessionManager.getInstance().invalidateSession(sessionId);
            auditService.log(user, "LOGOUT", "User logged out successfully.");
        }
    }

    @Override
    public User validateSession(String sessionId) {
        logger.debug("Authentication check: Validating session ID: {}", sessionId);
        Session session = SessionManager.getInstance().getSession(sessionId);
        if (session == null) {
            logger.warn("Session check failed: Invalid or expired session ID: {}", sessionId);
            throw new AuthenticationException("Session is invalid or expired. Please log in again.");
        }
        return session.getUser();
    }

    @Override
    public void changePassword(String sessionId, String oldPassword, String newPassword) {
        logger.info("Authentication request: Change password for active session");
        User user = validateSession(sessionId);

        PasswordPolicy.validate(newPassword);

        // Verify current password match
        if (!SecurityUtil.checkPassword(oldPassword, user.getPasswordHash())) {
            logger.warn("Password change rejected: Incorrect old password for user: {}", user.getUsername());
            throw new AuthenticationException("Current password verification failed.");
        }

        String newHash = SecurityUtil.hashPassword(newPassword);
        User updated = new User.Builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .username(user.getUsername())
                .passwordHash(newHash)
                .email(user.getEmail())
                .role(user.getRole())
                .status(user.getStatus())
                .createdAt(user.getCreatedAt())
                .build();

        userDAO.update(updated);
        auditService.log(updated, "PASSWORD_CHANGE", "Password updated successfully.");
        logger.info("Password updated successfully for user: {}", user.getUsername());
    }

    @Override
    public void resetPassword(String adminSessionId, String targetUsername, String newPassword) {
        logger.info("Authentication request: Admin reset password for user: {}", targetUsername);
        User admin = validateSession(adminSessionId);

        if (admin.getRole() != Role.ADMIN) {
            logger.warn("Password reset rejected: User: {} is not authorized as Admin.", admin.getUsername());
            throw new AuthenticationException("Access denied. Admin permissions required to reset passwords.");
        }

        User targetUser = userDAO.findByUsername(targetUsername.trim())
                .orElseThrow(() -> new EntityNotFoundException("User '" + targetUsername + "' was not found."));

        PasswordPolicy.validate(newPassword);

        String newHash = SecurityUtil.hashPassword(newPassword);
        User updated = new User.Builder()
                .id(targetUser.getId())
                .fullName(targetUser.getFullName())
                .username(targetUser.getUsername())
                .passwordHash(newHash)
                .email(targetUser.getEmail())
                .role(targetUser.getRole())
                .status(targetUser.getStatus())
                .createdAt(targetUser.getCreatedAt())
                .build();

        userDAO.update(updated);
        auditService.log(admin, "PASSWORD_RESET", "Admin reset password for user: " + targetUsername);
        logger.info("Admin successfully reset password for user: {}", targetUsername);
    }

    @Override
    public boolean isUserLocked(String username) {
        return loginAttemptService.isBlocked(username);
    }
}
