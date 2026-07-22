package com.libracore.service.impl;

import com.libracore.dao.BookDAO;
import com.libracore.dao.ReservationDAO;
import com.libracore.dao.UserDAO;
import com.libracore.database.TransactionManager;
import com.libracore.exception.BookUnavailableException;
import com.libracore.exception.BusinessRuleViolationException;
import com.libracore.exception.EntityNotFoundException;
import com.libracore.model.Book;
import com.libracore.model.Reservation;
import com.libracore.model.ReservationStatus;
import com.libracore.model.User;
import com.libracore.service.AuditService;
import com.libracore.service.ReservationService;
import com.libracore.validation.Validator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Implementation of ReservationService.
 */
public final class ReservationServiceImpl implements ReservationService {

    private static final Logger logger = LogManager.getLogger(ReservationServiceImpl.class);
    
    private final ConcurrentHashMap<Long, ReentrantLock> userLocks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, ReentrantLock> bookLocks = new ConcurrentHashMap<>();

    private ReentrantLock getUserLock(Long userId) {
        return userLocks.computeIfAbsent(userId, id -> new ReentrantLock());
    }

    private ReentrantLock getBookLock(Long bookId) {
        return bookLocks.computeIfAbsent(bookId, id -> new ReentrantLock());
    }

    private final ReservationDAO reservationDAO;
    private final UserDAO userDAO;
    private final BookDAO bookDAO;
    private final AuditService auditService;

    /**
     * Constructs ReservationServiceImpl.
     *
     * @param reservationDAO injected Reservation DAO.
     * @param userDAO injected User DAO.
     * @param bookDAO injected Book DAO.
     * @param auditService injected Audit Service.
     */
    public ReservationServiceImpl(ReservationDAO reservationDAO, UserDAO userDAO, BookDAO bookDAO, AuditService auditService) {
        this.reservationDAO = Objects.requireNonNull(reservationDAO, "ReservationDAO must not be null.");
        this.userDAO = Objects.requireNonNull(userDAO, "UserDAO must not be null.");
        this.bookDAO = Objects.requireNonNull(bookDAO, "BookDAO must not be null.");
        this.auditService = Objects.requireNonNull(auditService, "AuditService must not be null.");
    }

    @Override
    public Reservation createReservation(Long userId, Long bookId) {
        logger.info("Service request: Create reservation hold - User: {}, Book: {}", userId, bookId);
        Validator.validateId(userId, "User ID");
        Validator.validateId(bookId, "Book ID");
        
        ReentrantLock userLock = getUserLock(userId);
        ReentrantLock bookLock = getBookLock(bookId);
        
        userLock.lock();
        try {
            bookLock.lock();
            try {
                return TransactionManager.execute(() -> {
                    User user = userDAO.findById(userId)
                            .orElseThrow(() -> new EntityNotFoundException("User ID " + userId + " was not found."));
                    Book book = bookDAO.findById(bookId)
                            .orElseThrow(() -> new EntityNotFoundException("Book ID " + bookId + " was not found."));

                    if ("SUSPENDED".equalsIgnoreCase(user.getStatus())) {
                        logger.warn("Reservation rejected: User ID {} is currently suspended.", userId);
                        throw new BusinessRuleViolationException("Suspended users cannot place reservations on library books.");
                    }

                    if (book.getAvailableCopies() <= 0) {
                        logger.warn("Reservation rejected: Book ID {} has no copies available.", bookId);
                        throw new BookUnavailableException("No copies available for reservation. Please join the waitlist queue.");
                    }

                    // Book copies updates
                    book.decreaseAvailableCopies();
                    bookDAO.update(book);

                    Reservation reservation = new Reservation.Builder()
                            .user(user)
                            .book(book)
                            .reservationDate(LocalDateTime.now())
                            .expiryDate(LocalDateTime.now().plusDays(3))
                            .status(ReservationStatus.PENDING)
                            .build();

                    Reservation saved = reservationDAO.save(reservation);
                    auditService.log(user, "CREATE_RESERVATION", 
                            "Reserved book: " + book.getTitle() + " (Hold ID: " + saved.getId() + ")");
                    return saved;
                });
            } finally {
                bookLock.unlock();
            }
        } finally {
            userLock.unlock();
        }
    }

    @Override
    public void cancelReservation(Long reservationId) {
        logger.info("Service request: Cancel reservation ID: {}", reservationId);
        Validator.validateId(reservationId, "Reservation ID");
        
        Reservation tempRes = reservationDAO.findById(reservationId)
                .orElseThrow(() -> new EntityNotFoundException("Reservation ID " + reservationId + " was not found."));
        
        Long userId = tempRes.getUser().getId();
        Long bookId = tempRes.getBook().getId();
        
        ReentrantLock userLock = getUserLock(userId);
        ReentrantLock bookLock = getBookLock(bookId);
        
        userLock.lock();
        try {
            bookLock.lock();
            try {
                TransactionManager.execute(() -> {
                    Reservation reservation = reservationDAO.findById(reservationId)
                            .orElseThrow(() -> new EntityNotFoundException("Reservation ID " + reservationId + " was not found."));

                    if (reservation.getStatus() != ReservationStatus.PENDING) {
                        throw new BusinessRuleViolationException("Only PENDING holds can be cancelled. Current status: " + reservation.getStatus());
                    }

                    // Restore book inventory
                    Book book = reservation.getBook();
                    book.increaseAvailableCopies();
                    bookDAO.update(book);

                    Reservation updated = new Reservation.Builder()
                            .id(reservation.getId())
                            .user(reservation.getUser())
                            .book(book)
                            .reservationDate(reservation.getReservationDate())
                            .expiryDate(reservation.getExpiryDate())
                            .status(ReservationStatus.CANCELLED)
                            .build();

                    reservationDAO.update(updated);
                    auditService.log(reservation.getUser(), "CANCEL_RESERVATION", "Cancelled reservation ID: " + reservationId);
                    return null;
                });
            } finally {
                bookLock.unlock();
            }
        } finally {
            userLock.unlock();
        }
    }

    @Override
    public void fulfillReservation(Long reservationId) {
        logger.info("Service request: Fulfill reservation ID: {}", reservationId);
        Validator.validateId(reservationId, "Reservation ID");
        
        Reservation tempRes = reservationDAO.findById(reservationId)
                .orElseThrow(() -> new EntityNotFoundException("Reservation ID " + reservationId + " was not found."));
        
        Long userId = tempRes.getUser().getId();
        Long bookId = tempRes.getBook().getId();
        
        ReentrantLock userLock = getUserLock(userId);
        ReentrantLock bookLock = getBookLock(bookId);
        
        userLock.lock();
        try {
            bookLock.lock();
            try {
                TransactionManager.execute(() -> {
                    Reservation reservation = reservationDAO.findById(reservationId)
                            .orElseThrow(() -> new EntityNotFoundException("Reservation ID " + reservationId + " was not found."));

                    if (reservation.getStatus() != ReservationStatus.PENDING) {
                        throw new BusinessRuleViolationException("Only PENDING holds can be fulfilled.");
                    }

                    Reservation updated = new Reservation.Builder()
                            .id(reservation.getId())
                            .user(reservation.getUser())
                            .book(reservation.getBook())
                            .reservationDate(reservation.getReservationDate())
                            .expiryDate(reservation.getExpiryDate())
                            .status(ReservationStatus.FULFILLED)
                            .build();

                    reservationDAO.update(updated);
                    auditService.log(reservation.getUser(), "FULFILL_RESERVATION", "Fulfilled reservation hold ID: " + reservationId);
                    return null;
                });
            } finally {
                bookLock.unlock();
            }
        } finally {
            userLock.unlock();
        }
    }

    @Override
    public void processExpiredReservations() {
        logger.info("Service request: Scanning for expired book hold reservations...");
        
        TransactionManager.execute(() -> {
            List<Reservation> expiredList = reservationDAO.findExpiredReservations();
            if (expiredList.isEmpty()) {
                logger.info("No expired book hold reservations found.");
                return null;
            }

            logger.info("Processing {} expired hold reservations.", expiredList.size());
            for (Reservation res : expiredList) {
                // Reclaim inventory
                Book book = res.getBook();
                book.increaseAvailableCopies();
                bookDAO.update(book);

                Reservation updated = new Reservation.Builder()
                        .id(res.getId())
                        .user(res.getUser())
                        .book(book)
                        .reservationDate(res.getReservationDate())
                        .expiryDate(res.getExpiryDate())
                        .status(ReservationStatus.EXPIRED)
                        .build();

                reservationDAO.update(updated);
                auditService.log(res.getUser(), "RECLAIM_EXPIRED_RESERVATION", 
                        "Reservation ID " + res.getId() + " expired. Released copy of: " + book.getTitle());
            }
            return null;
        });
    }

    @Override
    public List<Reservation> getReservationsByUserId(Long userId) {
        logger.debug("Retrieving reservations for User ID: {}", userId);
        Validator.validateId(userId, "User ID");
        return reservationDAO.findByUserId(userId);
    }

    @Override
    public List<Reservation> getPendingReservationsForBook(Long bookId) {
        logger.debug("Retrieving pending reservations for Book ID: {}", bookId);
        Validator.validateId(bookId, "Book ID");
        return reservationDAO.findPendingByBookId(bookId);
    }
}
