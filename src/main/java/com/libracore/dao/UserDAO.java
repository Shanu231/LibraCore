package com.libracore.dao;

import com.libracore.model.User;
import java.util.Optional;

/**
 * Data Access Object interface for User entity.
 */
public interface UserDAO extends GenericDAO<User, Long> {

    /**
     * Locates a user by username.
     *
     * @param username the username to lookup.
     * @return an Optional wrapping the found user, or empty.
     */
    Optional<User> findByUsername(String username);

    /**
     * Locates a user by email address.
     *
     * @param email the email to lookup.
     * @return an Optional wrapping the found user, or empty.
     */
    Optional<User> findByEmail(String email);
}
