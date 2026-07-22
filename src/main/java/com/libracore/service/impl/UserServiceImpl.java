package com.libracore.service.impl;

import com.libracore.dao.UserDAO;
import com.libracore.exception.AuthenticationException;
import com.libracore.exception.BusinessRuleViolationException;
import com.libracore.exception.DuplicateEntityException;
import com.libracore.exception.EntityNotFoundException;
import com.libracore.model.Role;
import com.libracore.model.User;
import com.libracore.security.SecurityUtil;
import com.libracore.service.AuditService;
import com.libracore.service.UserService;
import com.libracore.validation.Validator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Implementation of UserService.
 */
public final class UserServiceImpl implements UserService {

    private static final Logger logger = LogManager.getLogger(UserServiceImpl.class);

    private final UserDAO userDAO;
    private final AuditService auditService;

    /**
     * Constructs UserServiceImpl.
     *
     * @param userDAO injected User DAO.
     * @param auditService injected Audit Service.
     */
    public UserServiceImpl(UserDAO userDAO, AuditService auditService) {
        this.userDAO = Objects.requireNonNull(userDAO, "UserDAO must not be null.");
        this.auditService = Objects.requireNonNull(auditService, "AuditService must not be null.");
    }

    @Override
    public User registerStudent(String fullName, String username, String email, String password) {
        return registerUser(fullName, username, email, password, Role.STUDENT);
    }

    @Override
    public User registerLibrarian(String fullName, String username, String email, String password) {
        return registerUser(fullName, username, email, password, Role.LIBRARIAN);
    }

    private User registerUser(String fullName, String username, String email, String password, Role role) {
        logger.info("Service request: Register user: {} (Role: {})", username, role);
        Validator.validateRequiredString(fullName, "Full Name");
        Validator.validateUsername(username);
        Validator.validateEmail(email);
        Validator.validatePasswordStrength(password);

        // Check duplicates
        if (userDAO.findByUsername(username.trim()).isPresent()) {
            logger.warn("User registration failed: username '{}' is already taken.", username);
            throw new DuplicateEntityException("Username '" + username + "' is already in use.");
        }
        if (userDAO.findByEmail(email.trim()).isPresent()) {
            logger.warn("User registration failed: email '{}' is already taken.", email);
            throw new DuplicateEntityException("Email address '" + email + "' is already in use.");
        }

        // Hashing plain-text credentials
        String hash = SecurityUtil.hashPassword(password);

        User newUser = new User.Builder()
                .fullName(fullName.trim())
                .username(username.trim())
                .passwordHash(hash)
                .email(email.trim().toLowerCase())
                .role(role)
                .status("ACTIVE")
                .createdAt(LocalDateTime.now())
                .build();

        User saved = userDAO.save(newUser);
        auditService.log(saved, "REGISTER_USER", "Registered user account for username: " + saved.getUsername());
        return saved;
    }

    @Override
    public User updateUser(User user) {
        logger.info("Service request: Update user ID: {}", user.getId());
        Objects.requireNonNull(user, "User parameter cannot be null.");
        Objects.requireNonNull(user.getId(), "User ID is required for update.");
        Validator.validateUsername(user.getUsername());
        Validator.validateEmail(user.getEmail());

        User existing = getUserById(user.getId());

        // Check conflicts for username change
        if (!existing.getUsername().equalsIgnoreCase(user.getUsername())) {
            Optional<User> conflict = userDAO.findByUsername(user.getUsername().trim());
            if (conflict.isPresent()) {
                logger.warn("User update failed: Username '{}' conflict.", user.getUsername());
                throw new DuplicateEntityException("Username '" + user.getUsername() + "' is already assigned to another user.");
            }
        }

        // Check conflicts for email change
        if (!existing.getEmail().equalsIgnoreCase(user.getEmail())) {
            Optional<User> conflict = userDAO.findByEmail(user.getEmail().trim());
            if (conflict.isPresent()) {
                logger.warn("User update failed: Email '{}' conflict.", user.getEmail());
                throw new DuplicateEntityException("Email address '" + user.getEmail() + "' is already assigned to another user.");
            }
        }

        User updated = userDAO.update(user);
        auditService.log(updated, "UPDATE_USER", "Updated user profile details.");
        return updated;
    }

    @Override
    public void suspendUser(Long userId) {
        logger.warn("Service request: Suspend user ID: {}", userId);
        User user = getUserById(userId);
        
        if ("SUSPENDED".equals(user.getStatus())) {
            logger.debug("User ID {} is already suspended.", userId);
            return;
        }

        User suspendedUser = new User.Builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .username(user.getUsername())
                .passwordHash(user.getPasswordHash())
                .email(user.getEmail())
                .role(user.getRole())
                .status("SUSPENDED")
                .createdAt(user.getCreatedAt())
                .build();

        userDAO.update(suspendedUser);
        auditService.log(suspendedUser, "SUSPEND_USER", "Suspended user account.");
    }

    @Override
    public void activateUser(Long userId) {
        logger.info("Service request: Activate user ID: {}", userId);
        User user = getUserById(userId);
        
        if ("ACTIVE".equals(user.getStatus())) {
            logger.debug("User ID {} is already active.", userId);
            return;
        }

        User activeUser = new User.Builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .username(user.getUsername())
                .passwordHash(user.getPasswordHash())
                .email(user.getEmail())
                .role(user.getRole())
                .status("ACTIVE")
                .createdAt(user.getCreatedAt())
                .build();

        userDAO.update(activeUser);
        auditService.log(activeUser, "ACTIVATE_USER", "Restored user account status to active.");
    }

    @Override
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        logger.info("Service request: Change password user ID: {}", userId);
        Validator.validatePasswordStrength(newPassword);

        User user = getUserById(userId);

        // Verify current password match
        if (!SecurityUtil.checkPassword(oldPassword, user.getPasswordHash())) {
            logger.warn("Password change failed: incorrect current credentials for user ID {}.", userId);
            throw new AuthenticationException("Current password credential verification failed.");
        }

        String newHash = SecurityUtil.hashPassword(newPassword);

        User updatedUser = new User.Builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .username(user.getUsername())
                .passwordHash(newHash)
                .email(user.getEmail())
                .role(user.getRole())
                .status(user.getStatus())
                .createdAt(user.getCreatedAt())
                .build();

        userDAO.update(updatedUser);
        auditService.log(updatedUser, "CHANGE_PASSWORD", "Password modified successfully.");
    }

    @Override
    public User getUserById(Long id) {
        logger.debug("Retrieving user by ID: {}", id);
        return userDAO.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User with ID " + id + " was not found."));
    }

    @Override
    public User getUserByUsername(String username) {
        logger.debug("Retrieving user by username: {}", username);
        Validator.validateRequiredString(username, "Username");
        return userDAO.findByUsername(username.trim())
                .orElseThrow(() -> new EntityNotFoundException("User with username '" + username + "' was not found."));
    }

    @Override
    public List<User> getAllUsers() {
        logger.debug("Retrieving all user records.");
        return userDAO.findAll();
    }
}
