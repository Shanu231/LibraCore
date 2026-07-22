package com.libracore.service;

import com.libracore.model.Category;
import java.util.List;
import java.util.Map;

/**
 * Service contract for Category management.
 */
public interface CategoryService {

    /**
     * Registers a new book Category.
     *
     * @param name unique category name.
     * @param description genre detail summary.
     * @return the created Category entity.
     */
    Category createCategory(String name, String description);

    /**
     * Finds a Category by its identifier.
     *
     * @param id the unique category identifier.
     * @return the Category entity.
     */
    Category getCategoryById(Integer id);

    /**
     * Finds a Category by name.
     *
     * @param name the unique category name.
     * @return the Category entity.
     */
    Category getCategoryByName(String name);

    /**
     * Retrieves all categories.
     *
     * @return a list of all categories.
     */
    List<Category> getAllCategories();

    /**
     * Updates category name and description details.
     *
     * @param category the Category to update.
     * @return the updated Category entity.
     */
    Category updateCategory(Category category);

    /**
     * Deletes a Category by its identifier.
     *
     * @param id the unique category identifier.
     */
    void deleteCategory(Integer id);

    /**
     * Computes statistics mapping category names to total book counts.
     *
     * @return a map of category names to counts of cataloged books.
     */
    Map<String, Integer> getCategoryStatistics();
}
