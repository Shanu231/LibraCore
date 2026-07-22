package com.libracore.service;

import com.libracore.model.User;
import java.util.List;

/**
 * Service contract for User profile management and administrative actions.
 */
public interface UserService {

    /**
     * Registers a new Student user.
     *
     * @param fullName student full name.
     * @param username unique student username.
     * @param email unique student email.
     * @param password raw strong password.
     * @return the registered Student User entity.
     */
    User registerStudent(String fullName, String username, String email, String password);

    /**
     * Registers a new Librarian user.
     *
     * @param fullName librarian full name.
     * @param username unique librarian username.
     * @param email unique librarian email.
     * @param password raw strong password.
     * @return the registered Librarian User entity.
     */
    User registerLibrarian(String fullName, String username, String email, String password);

    /**
     * Updates profile details of an existing user.
     *
     * @param user the User containing updated values.
     * @return the updated User entity.
     */
    User updateUser(User user);

    /**
     * Suspends a user account (blocks loan actions).
     *
     * @param userId target user ID.
     */
    void suspendUser(Long userId);

    /**
     * Restores a suspended user account to ACTIVE status.
     *
     * @param userId target user ID.
     */
    void activateUser(Long userId);

    /**
     * Updates account password after verifying current credentials.
     *
     * @param userId target user ID.
     * @param oldPassword plain text old password candidate.
     * @param newPassword plain text new password candidate.
     */
    void changePassword(Long userId, String oldPassword, String newPassword);

    /**
     * Finds a user by unique identifier.
     *
     * @param id target user ID.
     * @return the User entity.
     */
    User getUserById(Long id);

    /**
     * Finds a user by unique username.
     *
     * @param username unique username.
     * @return the User entity.
     */
    User getUserByUsername(String username);

    /**
     * Retrieves all registered users.
     *
     * @return a list of all users.
     */
    List<User> getAllUsers();
}
