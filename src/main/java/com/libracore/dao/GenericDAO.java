package com.libracore.dao;

import java.util.List;
import java.util.Optional;

/**
 * Generic Data Access Object contract for basic CRUD operations.
 *
 * @param <T> the type of domain entity.
 * @param <ID> the identifier type of the entity.
 */
public interface GenericDAO<T, ID> {

    /**
     * Persists a new domain entity into the database.
     *
     * @param entity the entity to save.
     * @return the saved entity, potentially with auto-generated ID.
     */
    T save(T entity);

    /**
     * Locates an entity by its identifier.
     *
     * @param id the target identifier.
     * @return an Optional wrapping the found entity, or empty.
     */
    Optional<T> findById(ID id);

    /**
     * Retrieves all instances of this entity.
     *
     * @return a list of all domain entities.
     */
    List<T> findAll();

    /**
     * Updates an existing entity's details.
     *
     * @param entity the entity containing updated fields.
     * @return the updated entity.
     */
    T update(T entity);

    /**
     * Deletes an entity by its identifier.
     *
     * @param id the identifier of the entity to delete.
     */
    void deleteById(ID id);
}
