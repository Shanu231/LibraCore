package com.libracore.service.impl;

import com.libracore.dao.BookDAO;
import com.libracore.exception.BusinessRuleViolationException;
import com.libracore.exception.DuplicateEntityException;
import com.libracore.exception.EntityNotFoundException;
import com.libracore.model.Book;
import com.libracore.service.AuditService;
import com.libracore.service.BookService;
import com.libracore.validation.Validator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Implementation of BookService.
 */
public final class BookServiceImpl implements BookService {

    private static final Logger logger = LogManager.getLogger(BookServiceImpl.class);
    
    private final ConcurrentHashMap<Long, ReentrantLock> bookLocks = new ConcurrentHashMap<>();

    private ReentrantLock getBookLock(Long bookId) {
        return bookLocks.computeIfAbsent(bookId, id -> new ReentrantLock());
    }

    private final BookDAO bookDAO;
    private final AuditService auditService;

    /**
     * Constructs BookServiceImpl.
     *
     * @param bookDAO injected Book DAO.
     * @param auditService injected Audit Service.
     */
    public BookServiceImpl(BookDAO bookDAO, AuditService auditService) {
        this.bookDAO = Objects.requireNonNull(bookDAO, "BookDAO must not be null.");
        this.auditService = Objects.requireNonNull(auditService, "AuditService must not be null.");
    }

    @Override
    public Book addBook(Book book) {
        logger.info("Service request: Add new book: {}", book.getTitle());
        Objects.requireNonNull(book, "Book parameter cannot be null.");
        
        // Formats and parameter validation
        Validator.validateIsbn(book.getIsbn());
        Validator.validateRequiredString(book.getTitle(), "Book Title");
        Validator.validateRequiredString(book.getAuthor(), "Book Author");

        Optional<Book> existing = bookDAO.findByIsbn(book.getIsbn().trim());
        if (existing.isPresent()) {
            logger.warn("Book registration rejected: ISBN '{}' already exists.", book.getIsbn());
            throw new DuplicateEntityException("A book with ISBN '" + book.getIsbn() + "' already exists.");
        }

        Book saved = bookDAO.save(book);
        auditService.log(null, "ADD_BOOK", "Registered book: " + saved.getTitle() + " (ISBN: " + saved.getIsbn() + ")");
        return saved;
    }

    @Override
    public Book updateBook(Book book) {
        logger.info("Service request: Update book ID: {}", book.getId());
        Objects.requireNonNull(book, "Book parameter cannot be null.");
        Objects.requireNonNull(book.getId(), "Book ID is required for update.");
        Validator.validateIsbn(book.getIsbn());
        Validator.validateRequiredString(book.getTitle(), "Book Title");

        ReentrantLock lock = getBookLock(book.getId());
        lock.lock();
        try {
            Book existing = getBookById(book.getId());

            // Check for ISBN conflict if changed
            if (!existing.getIsbn().equalsIgnoreCase(book.getIsbn())) {
                Optional<Book> conflict = bookDAO.findByIsbn(book.getIsbn().trim());
                if (conflict.isPresent()) {
                    logger.warn("Book update rejected: ISBN '{}' already assigned to another book.", book.getIsbn());
                    throw new DuplicateEntityException("ISBN '" + book.getIsbn() + "' is already assigned to another book.");
                }
            }

            Book updated = bookDAO.update(book);
            auditService.log(null, "UPDATE_BOOK", "Updated book record ID: " + updated.getId());
            return updated;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void deleteBook(Long id) {
        logger.warn("Service request: Delete book ID: {}", id);
        Validator.validateId(id, "Book ID");
        
        ReentrantLock lock = getBookLock(id);
        lock.lock();
        try {
            Book existing = getBookById(id);

            // Logical validation using domain state rather than running costly queries.
            // If available copies < total copies, then copies are currently checked out.
            int checkedOut = existing.getTotalCopies() - existing.getAvailableCopies();
            if (checkedOut > 0) {
                logger.error("Book deletion failed: book ID {} has {} copies checked out.", id, checkedOut);
                throw new BusinessRuleViolationException("Cannot delete book with active checked-out copies (" + checkedOut + " copies active).");
            }

            bookDAO.deleteById(id);
            auditService.log(null, "DELETE_BOOK", "Deleted book: " + existing.getTitle());
        } finally {
            lock.unlock();
        }
    }

    @Override
    public Book getBookById(Long id) {
        logger.debug("Retrieving book by ID: {}", id);
        Validator.validateId(id, "Book ID");
        return bookDAO.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Book with ID " + id + " was not found."));
    }

    @Override
    public Book getBookByIsbn(String isbn) {
        logger.debug("Retrieving book by ISBN: {}", isbn);
        Validator.validateRequiredString(isbn, "ISBN");
        return bookDAO.findByIsbn(isbn.trim())
                .orElseThrow(() -> new EntityNotFoundException("Book with ISBN '" + isbn + "' was not found."));
    }

    @Override
    public List<Book> searchBooks(String query, String categoryName, int page, int pageSize, String sortBy, String sortOrder) {
        logger.debug("Searching book catalog - Query: {}, Category: {}, Page: {}, PageSize: {}", 
                query, categoryName, page, pageSize);
        Validator.validateRange(page, 1, 1000000, "Page");
        Validator.validateRange(pageSize, 1, 100, "Page Size");

        int offset = (page - 1) * pageSize;
        return bookDAO.searchBooks(query, categoryName, offset, pageSize, sortBy, sortOrder);
    }

    @Override
    public int countBooks(String query, String categoryName) {
        logger.debug("Counting books matching query: {}, category: {}", query, categoryName);
        return bookDAO.countBooks(query, categoryName);
    }

    @Override
    public void updateInventory(Long bookId, int totalCopies) {
        logger.info("Service request: Adjust inventory book ID: {}, new total copies: {}", bookId, totalCopies);
        Validator.validateId(bookId, "Book ID");
        Validator.validateRange(totalCopies, 0, 10000, "Total Copies");

        ReentrantLock lock = getBookLock(bookId);
        lock.lock();
        try {
            Book existing = getBookById(bookId);
            int activeCheckouts = existing.getTotalCopies() - existing.getAvailableCopies();

            if (totalCopies < activeCheckouts) {
                logger.error("Inventory adjustment failed: new total ({}) cannot be lower than active checkouts ({}).", 
                        totalCopies, activeCheckouts);
                throw new BusinessRuleViolationException(
                    "Cannot reduce inventory below active borrow count. Active loans: " + activeCheckouts
                );
            }

            int newAvailable = totalCopies - activeCheckouts;
            Book adjustedBook = new Book.Builder()
                    .id(existing.getId())
                    .title(existing.getTitle())
                    .isbn(existing.getIsbn())
                    .author(existing.getAuthor())
                    .publisher(existing.getPublisher())
                    .publicationYear(existing.getPublicationYear())
                    .totalCopies(totalCopies)
                    .availableCopies(newAvailable)
                    .category(existing.getCategory())
                    .createdAt(existing.getCreatedAt())
                    .build();

            bookDAO.update(adjustedBook);
            auditService.log(null, "UPDATE_INVENTORY", 
                    "Adjusted inventory for book: " + existing.getTitle() + " (Total: " + totalCopies + ", Available: " + newAvailable + ")");
        } finally {
            lock.unlock();
        }
    }
}
