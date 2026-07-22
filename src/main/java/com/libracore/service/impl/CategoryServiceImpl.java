package com.libracore.service.impl;

import com.libracore.dao.BookDAO;
import com.libracore.dao.CategoryDAO;
import com.libracore.exception.DuplicateEntityException;
import com.libracore.exception.EntityNotFoundException;
import com.libracore.model.Category;
import com.libracore.service.AuditService;
import com.libracore.service.CategoryService;
import com.libracore.validation.Validator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Implementation of CategoryService.
 */
public final class CategoryServiceImpl implements CategoryService {

    private static final Logger logger = LogManager.getLogger(CategoryServiceImpl.class);
    
    private final CategoryDAO categoryDAO;
    private final BookDAO bookDAO;
    private final AuditService auditService;

    /**
     * Constructs CategoryServiceImpl.
     *
     * @param categoryDAO injected Category DAO.
     * @param bookDAO injected Book DAO.
     * @param auditService injected Audit Service.
     */
    public CategoryServiceImpl(CategoryDAO categoryDAO, BookDAO bookDAO, AuditService auditService) {
        this.categoryDAO = Objects.requireNonNull(categoryDAO, "CategoryDAO must not be null.");
        this.bookDAO = Objects.requireNonNull(bookDAO, "BookDAO must not be null.");
        this.auditService = Objects.requireNonNull(auditService, "AuditService must not be null.");
    }

    @Override
    public Category createCategory(String name, String description) {
        logger.info("Service request: Create category with name: {}", name);
        Validator.validateRequiredString(name, "Category Name");
        
        Optional<Category> existing = categoryDAO.findByName(name.trim());
        if (existing.isPresent()) {
            logger.warn("Category creation rejected: Name '{}' is already in use.", name);
            throw new DuplicateEntityException("A category named '" + name + "' already exists.");
        }

        Category category = new Category.Builder()
                .name(name.trim())
                .description(description)
                .build();

        Category saved = categoryDAO.save(category);
        auditService.log(null, "ADD_CATEGORY", "Added new category: " + saved.getName());
        return saved;
    }

    @Override
    public Category getCategoryById(Integer id) {
        logger.debug("Retrieving category by ID: {}", id);
        return categoryDAO.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Category with ID " + id + " was not found."));
    }

    @Override
    public Category getCategoryByName(String name) {
        logger.debug("Retrieving category by name: {}", name);
        Validator.validateRequiredString(name, "Category Name");
        return categoryDAO.findByName(name.trim())
                .orElseThrow(() -> new EntityNotFoundException("Category with name '" + name + "' was not found."));
    }

    @Override
    public List<Category> getAllCategories() {
        logger.debug("Retrieving all categories from database.");
        return categoryDAO.findAll();
    }

    @Override
    public Category updateCategory(Category category) {
        logger.info("Service request: Update category ID: {}", category.getId());
        Objects.requireNonNull(category, "Category entity to update must not be null.");
        Objects.requireNonNull(category.getId(), "Category ID is required for update operations.");
        Validator.validateRequiredString(category.getName(), "Category Name");

        // Verify category exists
        Category existing = getCategoryById(category.getId());
        
        // If name changed, check duplicates
        if (!existing.getName().equalsIgnoreCase(category.getName())) {
            Optional<Category> duplicate = categoryDAO.findByName(category.getName().trim());
            if (duplicate.isPresent()) {
                logger.warn("Category update rejected: Name '{}' conflict.", category.getName());
                throw new DuplicateEntityException("A category named '" + category.getName() + "' already exists.");
            }
        }

        Category updated = categoryDAO.update(category);
        auditService.log(null, "UPDATE_CATEGORY", "Updated category ID: " + updated.getId());
        return updated;
    }

    @Override
    public void deleteCategory(Integer id) {
        logger.warn("Service request: Delete category ID: {}", id);
        Category existing = getCategoryById(id);
        
        // Prevent deletion if books are assigned to it to preserve database referential integrity
        int count = bookDAO.countBooks(null, existing.getName());
        if (count > 0) {
            logger.error("Category deletion failed: category ID {} has {} active books assigned.", id, count);
            throw new IllegalStateException("Category contains active books. Reassign or delete books first.");
        }

        categoryDAO.deleteById(id);
        auditService.log(null, "DELETE_CATEGORY", "Deleted category: " + existing.getName());
    }

    @Override
    public Map<String, Integer> getCategoryStatistics() {
        logger.debug("Computing category-wise book count statistics.");
        Map<String, Integer> stats = new HashMap<>();
        List<Category> categories = categoryDAO.findAll();
        for (Category cat : categories) {
            int count = bookDAO.countBooks(null, cat.getName());
            stats.put(cat.getName(), count);
        }
        return stats;
    }
}
