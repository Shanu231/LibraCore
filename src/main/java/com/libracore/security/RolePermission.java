package com.libracore.security;

/**
 * Enumerates all granular permissions within the system, separating actions
 * to enforce Role-Based Access Control (RBAC).
 */
public enum RolePermission {
    // Admin Permissions
    MANAGE_USERS,
    MANAGE_BOOKS,
    DELETE_BOOKS,
    EXPORT_REPORTS,
    VIEW_DASHBOARD,

    // Librarian Permissions
    BORROW_BOOKS,
    RETURN_BOOKS,
    MANAGE_INVENTORY,
    VIEW_REPORTS,

    // Student Permissions
    SEARCH_BOOKS,
    VIEW_HISTORY
}
