package com.libracore.model;

import com.libracore.exception.ValidationException;
import java.util.Objects;

/**
 * Domain entity representing a book genre or category.
 */
public final class Category {
    private final Integer id;
    private final String name;
    private final String description;

    private Category(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.description = builder.description;
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Category category = (Category) o;
        return Objects.equals(id, category.id) &&
               Objects.equals(name, category.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name);
    }

    @Override
    public String toString() {
        return "Category{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", description='" + description + '\'' +
                '}';
    }

    /**
     * Builder for the Category entity.
     */
    public static class Builder {
        private Integer id;
        private String name;
        private String description;

        public Builder id(Integer id) {
            this.id = id;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        /**
         * Validates fields and constructs a Category entity.
         *
         * @return a Category entity.
         * @throws ValidationException if validations fail.
         */
        public Category build() {
            validate();
            return new Category(this);
        }

        private void validate() {
            if (name == null || name.trim().isEmpty()) {
                throw new ValidationException("Category name cannot be null or empty.");
            }
            if (name.trim().length() < 2) {
                throw new ValidationException("Category name must be at least 2 characters long.");
            }
        }
    }
}
