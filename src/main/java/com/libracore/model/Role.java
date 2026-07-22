package com.libracore.model;

/**
 * Represents system roles for role-based authorization.
 */
public enum Role {
    /**
     * System Administrator role with full access permissions.
     */
    ADMIN,

    /**
     * Librarian role responsible for managing books, check-outs, and returns.
     */
    LIBRARIAN,

    /**
     * Student role representing general library members.
     */
    STUDENT
}
