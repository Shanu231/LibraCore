package com.libracore.service.impl;

import com.libracore.dao.BookDAO;
import com.libracore.dao.UserDAO;
import com.libracore.dao.WaitlistDAO;
import com.libracore.exception.DuplicateEntityException;
import com.libracore.exception.EntityNotFoundException;
import com.libracore.model.Book;
import com.libracore.model.User;
import com.libracore.model.WaitlistEntry;
import com.libracore.service.AuditService;
import com.libracore.service.WaitlistService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Implementation of WaitlistService.
 */
public final class WaitlistServiceImpl implements WaitlistService {

    private static final Logger logger = LogManager.getLogger(WaitlistServiceImpl.class);

    private final WaitlistDAO waitlistDAO;
    private final UserDAO userDAO;
    private final BookDAO bookDAO;
    private final AuditService auditService;

    /**
     * Constructs WaitlistServiceImpl.
     *
     * @param waitlistDAO injected Waitlist DAO.
     * @param userDAO injected User DAO.
     * @param bookDAO injected Book DAO.
     * @param auditService injected Audit Service.
     */
    public WaitlistServiceImpl(WaitlistDAO waitlistDAO, UserDAO userDAO, BookDAO bookDAO, AuditService auditService) {
        this.waitlistDAO = Objects.requireNonNull(waitlistDAO, "WaitlistDAO must not be null.");
        this.userDAO = Objects.requireNonNull(userDAO, "UserDAO must not be null.");
        this.bookDAO = Objects.requireNonNull(bookDAO, "BookDAO must not be null.");
        this.auditService = Objects.requireNonNull(auditService, "AuditService must not be null.");
    }

    @Override
    public WaitlistEntry addToWaitlist(Long userId, Long bookId) {
        logger.info("Service request: Add user ID {} to waitlist for book ID {}", userId, bookId);
        
        User user = userDAO.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User ID " + userId + " was not found."));
        Book book = bookDAO.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("Book ID " + bookId + " was not found."));

        Optional<WaitlistEntry> existing = waitlistDAO.findByUserAndBook(userId, bookId);
        if (existing.isPresent()) {
            logger.warn("Waitlist request rejected: user ID {} is already waitlisted for book ID {}.", userId, bookId);
            throw new DuplicateEntityException("User is already in the waitlist queue for this book.");
        }

        int position = waitlistDAO.getNextQueuePosition(bookId);

        WaitlistEntry entry = new WaitlistEntry.Builder()
                .user(user)
                .book(book)
                .queuePosition(position)
                .joinedAt(LocalDateTime.now())
                .build();

        WaitlistEntry saved = waitlistDAO.save(entry);
        auditService.log(user, "JOIN_WAITLIST", "Joined waitlist for book: " + book.getTitle() + " at position: " + position);
        return saved;
    }

    @Override
    public void removeFromWaitlist(Long userId, Long bookId) {
        logger.warn("Service request: Remove user ID {} from waitlist for book ID {}", userId, bookId);
        
        User user = userDAO.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User ID " + userId + " was not found."));
        Book book = bookDAO.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("Book ID " + bookId + " was not found."));

        waitlistDAO.removeUserFromWaitlist(userId, bookId);
        auditService.log(user, "LEAVE_WAITLIST", "Removed from waitlist queue for book: " + book.getTitle());
    }

    @Override
    public Optional<WaitlistEntry> getNextInQueue(Long bookId) {
        logger.debug("Querying next waitlist candidate for Book ID: {}", bookId);
        List<WaitlistEntry> queue = waitlistDAO.findByBookId(bookId);
        if (queue.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(queue.get(0));
    }

    @Override
    public List<WaitlistEntry> getQueueForBook(Long bookId) {
        logger.debug("Retrieving waitlist queue for Book ID: {}", bookId);
        return waitlistDAO.findByBookId(bookId);
    }
}
