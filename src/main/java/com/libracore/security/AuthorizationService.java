package com.libracore.security;

import com.libracore.model.User;

/**
 * Service contract for verifying user roles and validating permissions.
 */
public interface AuthorizationService {

    /**
     * Evaluates if a user is authorized for a permission.
     *
     * @param user target user profile to evaluate.
     * @param permission target permission.
     * @return true if permitted, false otherwise.
     */
    boolean hasPermission(User user, RolePermission permission);

    /**
     * Validates permission for user, throwing AuthorizationException on access denial.
     *
     * @param user target user.
     * @param permission target permission.
     */
    void authorize(User user, RolePermission permission);

    /**
     * Validates permission for a session context, throwing AuthorizationException on access denial.
     *
     * @param sessionId target session ID.
     * @param permission target permission.
     */
    void authorizeSession(String sessionId, RolePermission permission);
}
