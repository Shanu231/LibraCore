package com.libracore.dao;

import com.libracore.model.Book;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object interface for Book entity.
 */
public interface BookDAO extends GenericDAO<Book, Long> {

    /**
     * Locates a book by its unique ISBN.
     *
     * @param isbn the ISBN identifier.
     * @return an Optional wrapping the found book, or empty.
     */
    Optional<Book> findByIsbn(String isbn);

    /**
     * Queries books matching a search string and category with pagination and sorting.
     *
     * @param query search filter for title/author/ISBN (null or empty for none).
     * @param categoryName filter for category name (null or empty for none).
     * @param offset starting record index.
     * @param limit maximum record count returned.
     * @param sortBy column to sort by.
     * @param sortOrder ASC or DESC.
     * @return a list of books matching the criteria.
     */
    List<Book> searchBooks(String query, String categoryName, int offset, int limit, String sortBy, String sortOrder);

    /**
     * Counts the total number of books matching search query and category filters.
     *
     * @param query search filter for title/author/ISBN (null or empty for none).
     * @param categoryName filter for category name (null or empty for none).
     * @return the total count of matching books.
     */
    int countBooks(String query, String categoryName);
}
