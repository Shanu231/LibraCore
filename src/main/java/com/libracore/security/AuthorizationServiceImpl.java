package com.libracore.security;

import com.libracore.exception.AuthorizationException;
import com.libracore.model.Role;
import com.libracore.model.User;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Implementation of AuthorizationService employing the Strategy Pattern for permission checks.
 */
public final class AuthorizationServiceImpl implements AuthorizationService {

    private static final Logger logger = LogManager.getLogger(AuthorizationServiceImpl.class);
    private final Map<Role, PermissionStrategy> strategies = new HashMap<>();

    /**
     * Constructs AuthorizationServiceImpl and registers role permission strategies.
     */
    public AuthorizationServiceImpl() {
        strategies.put(Role.ADMIN, new AdminPermissionStrategy());
        strategies.put(Role.LIBRARIAN, new LibrarianPermissionStrategy());
        strategies.put(Role.STUDENT, new StudentPermissionStrategy());
    }

    @Override
    public boolean hasPermission(User user, RolePermission permission) {
        if (user == null || permission == null) {
            return false;
        }
        PermissionStrategy strategy = strategies.get(user.getRole());
        return strategy != null && strategy.isAuthorized(user, permission);
    }

    @Override
    public void authorize(User user, RolePermission permission) {
        if (!hasPermission(user, permission)) {
            logger.error("Access Denied: User '{}' does not possess required permission '{}'", 
                    user != null ? user.getUsername() : "anonymous", permission);
            throw new AuthorizationException("Access denied. You do not have permission to execute this operation.");
        }
    }

    @Override
    public void authorizeSession(String sessionId, RolePermission permission) {
        Session session = SessionManager.getInstance().getSession(sessionId);
        if (session == null) {
            logger.error("Access Denied: Session ID is invalid or has expired.");
            throw new AuthorizationException("Access denied. Active session required.");
        }
        authorize(session.getUser(), permission);
    }

    /**
     * Strategy interface for evaluating permission criteria.
     */
    private interface PermissionStrategy {
        boolean isAuthorized(User user, RolePermission permission);
    }

    /**
     * Strategy for Admin Role permissions.
     */
    private static class AdminPermissionStrategy implements PermissionStrategy {
        private final Set<RolePermission> permissions = EnumSet.of(
                RolePermission.MANAGE_USERS,
                RolePermission.MANAGE_BOOKS,
                RolePermission.DELETE_BOOKS,
                RolePermission.EXPORT_REPORTS,
                RolePermission.VIEW_DASHBOARD,
                RolePermission.SEARCH_BOOKS,
                RolePermission.VIEW_HISTORY
        );

        @Override
        public boolean isAuthorized(User user, RolePermission permission) {
            return permissions.contains(permission);
        }
    }

    /**
     * Strategy for Librarian Role permissions.
     */
    private static class LibrarianPermissionStrategy implements PermissionStrategy {
        private final Set<RolePermission> permissions = EnumSet.of(
                RolePermission.BORROW_BOOKS,
                RolePermission.RETURN_BOOKS,
                RolePermission.MANAGE_INVENTORY,
                RolePermission.VIEW_REPORTS,
                RolePermission.SEARCH_BOOKS,
                RolePermission.VIEW_HISTORY
        );

        @Override
        public boolean isAuthorized(User user, RolePermission permission) {
            return permissions.contains(permission);
        }
    }

    /**
     * Strategy for Student Role permissions.
     */
    private static class StudentPermissionStrategy implements PermissionStrategy {
        private final Set<RolePermission> permissions = EnumSet.of(
                RolePermission.SEARCH_BOOKS,
                RolePermission.VIEW_HISTORY
        );

        @Override
        public boolean isAuthorized(User user, RolePermission permission) {
            return permissions.contains(permission);
        }
    }
}
