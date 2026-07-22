package com.libracore.service;

import com.libracore.model.Book;
import java.util.List;

/**
 * Service contract for Book catalog and inventory operations.
 */
public interface BookService {

    /**
     * Registers a new book into the library catalog.
     *
     * @param book the Book to register.
     * @return the saved Book entity.
     */
    Book addBook(Book book);

    /**
     * Updates an existing book metadata or stock numbers.
     *
     * @param book the Book to update.
     * @return the updated Book entity.
     */
    Book updateBook(Book book);

    /**
     * Deletes a book from the catalog.
     * Fails if there are active borrow transactions.
     *
     * @param id the unique book identifier.
     */
    void deleteBook(Long id);

    /**
     * Finds a book by identifier.
     *
     * @param id the unique book identifier.
     * @return the Book entity.
     */
    Book getBookById(Long id);

    /**
     * Finds a book by unique ISBN.
     *
     * @param isbn the book ISBN.
     * @return the Book entity.
     */
    Book getBookByIsbn(String isbn);

    /**
     * Searches books by keywords, category, sorting, and pagination.
     *
     * @param query search query matching title/author/ISBN (null/empty for none).
     * @param categoryName filter for category name (null/empty for none).
     * @param page page number (1-indexed).
     * @param pageSize records count per page.
     * @param sortBy column to sort by.
     * @param sortOrder sorting order ASC/DESC.
     * @return a list of books matching the search.
     */
    List<Book> searchBooks(String query, String categoryName, int page, int pageSize, String sortBy, String sortOrder);

    /**
     * Computes count of books matching keywords and category filters.
     *
     * @param query search query.
     * @param categoryName category filter name.
     * @return count of matching books.
     */
    int countBooks(String query, String categoryName);

    /**
     * Updates the total copies inventory of a book.
     *
     * @param bookId target book.
     * @param totalCopies new total count.
     */
    void updateInventory(Long bookId, int totalCopies);
}
