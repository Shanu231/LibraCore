package com.libracore.dao;

import com.libracore.model.Category;
import java.util.Optional;

/**
 * Data Access Object interface for Category entity.
 */
public interface CategoryDAO extends GenericDAO<Category, Integer> {

    /**
     * Locates a category by its unique name.
     *
     * @param name the name of the category.
     * @return an Optional wrapping the found category, or empty.
     */
    Optional<Category> findByName(String name);
}
