package com.libracore.service.impl;

import com.libracore.dao.BookDAO;
import com.libracore.dao.BorrowTransactionDAO;
import com.libracore.dao.FinePaymentDAO;
import com.libracore.dao.ReservationDAO;
import com.libracore.dao.UserDAO;
import com.libracore.dao.WaitlistDAO;
import com.libracore.database.TransactionManager;
import com.libracore.exception.BookUnavailableException;
import com.libracore.exception.BusinessRuleViolationException;
import com.libracore.exception.EntityNotFoundException;
import com.libracore.model.Book;
import com.libracore.model.BorrowTransaction;
import com.libracore.model.FinePayment;
import com.libracore.model.PaymentStatus;
import com.libracore.model.Reservation;
import com.libracore.model.ReservationStatus;
import com.libracore.model.TransactionStatus;
import com.libracore.model.User;
import com.libracore.model.WaitlistEntry;
import com.libracore.service.AuditService;
import com.libracore.service.BorrowService;
import com.libracore.validation.Validator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Implementation of BorrowService.
 */
public final class BorrowServiceImpl implements BorrowService {

    private static final Logger logger = LogManager.getLogger(BorrowServiceImpl.class);
    
    private final ConcurrentHashMap<Long, ReentrantLock> userLocks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, ReentrantLock> bookLocks = new ConcurrentHashMap<>();

    private ReentrantLock getUserLock(Long userId) {
        return userLocks.computeIfAbsent(userId, id -> new ReentrantLock());
    }

    private ReentrantLock getBookLock(Long bookId) {
        return bookLocks.computeIfAbsent(bookId, id -> new ReentrantLock());
    }

    private final BorrowTransactionDAO borrowTransactionDAO;
    private final FinePaymentDAO finePaymentDAO;
    private final BookDAO bookDAO;
    private final UserDAO userDAO;
    private final ReservationDAO reservationDAO;
    private final WaitlistDAO waitlistDAO;
    private final AuditService auditService;

    /**
     * Constructs BorrowServiceImpl.
     *
     * @param borrowTransactionDAO injected transaction DAO.
     * @param finePaymentDAO injected fine payment DAO.
     * @param bookDAO injected book DAO.
     * @param userDAO injected user DAO.
     * @param reservationDAO injected reservation DAO.
     * @param waitlistDAO injected waitlist DAO.
     * @param auditService injected audit service.
     */
    public BorrowServiceImpl(
            BorrowTransactionDAO borrowTransactionDAO,
            FinePaymentDAO finePaymentDAO,
            BookDAO bookDAO,
            UserDAO userDAO,
            ReservationDAO reservationDAO,
            WaitlistDAO waitlistDAO,
            AuditService auditService) {
        this.borrowTransactionDAO = Objects.requireNonNull(borrowTransactionDAO, "BorrowTransactionDAO must not be null.");
        this.finePaymentDAO = Objects.requireNonNull(finePaymentDAO, "FinePaymentDAO must not be null.");
        this.bookDAO = Objects.requireNonNull(bookDAO, "BookDAO must not be null.");
        this.userDAO = Objects.requireNonNull(userDAO, "UserDAO must not be null.");
        this.reservationDAO = Objects.requireNonNull(reservationDAO, "ReservationDAO must not be null.");
        this.waitlistDAO = Objects.requireNonNull(waitlistDAO, "WaitlistDAO must not be null.");
        this.auditService = Objects.requireNonNull(auditService, "AuditService must not be null.");
    }

    @Override
    public BorrowTransaction borrowBook(Long userId, Long bookId) {
        logger.info("Service request: Issue book ID {} to user ID {}", bookId, userId);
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

                    // 1. Verify user status
                    if ("SUSPENDED".equalsIgnoreCase(user.getStatus())) {
                        logger.warn("Borrow request rejected: User ID {} is suspended.", userId);
                        throw new BusinessRuleViolationException("Suspended users are blocked from borrowing library items.");
                    }

                    // 2. Verify outstanding unpaid fines
                    List<FinePayment> unpaidFines = finePaymentDAO.findUnpaidFinesByUserId(userId);
                    if (!unpaidFines.isEmpty()) {
                        logger.warn("Borrow request rejected: User ID {} has outstanding unpaid fines.", userId);
                        throw new BusinessRuleViolationException("Borrowing blocked. Outstanding unpaid late fees found.");
                    }

                    // 3. Verify loan limit (max 5 active check-outs)
                    List<BorrowTransaction> activeLoans = borrowTransactionDAO.findActiveByUserId(userId);
                    if (activeLoans.size() >= 5) {
                        logger.warn("Borrow request rejected: User ID {} reached borrowing limit.", userId);
                        throw new BusinessRuleViolationException("Maximum borrow limit reached (5 active check-outs allowed).");
                    }

                    // 4. Prevent duplicate borrow of the same book title
                    boolean duplicate = activeLoans.stream().anyMatch(t -> t.getBook().getId().equals(bookId));
                    if (duplicate) {
                        logger.warn("Borrow request rejected: User ID {} already holds an active loan for Book ID {}.", userId, bookId);
                        throw new BusinessRuleViolationException("Duplicate borrowing blocked. You already hold an active checkout of this book.");
                    }

                    // 5. Manage book reservations
                    List<Reservation> pendingHolds = reservationDAO.findPendingByBookId(bookId);
                    Optional<Reservation> userHold = pendingHolds.stream()
                            .filter(r -> r.getUser().getId().equals(userId))
                            .findFirst();

                    if (userHold.isPresent()) {
                        logger.info("Fulfilling active reservation hold ID: {}", userHold.get().getId());
                        Reservation res = userHold.get();
                        // Update reservation hold status to FULFILLED
                        Reservation updatedRes = new Reservation.Builder()
                                .id(res.getId())
                                .user(res.getUser())
                                .book(res.getBook())
                                .reservationDate(res.getReservationDate())
                                .expiryDate(res.getExpiryDate())
                                .status(ReservationStatus.FULFILLED)
                                .build();
                        reservationDAO.update(updatedRes);
                        // Note: available_copies was already decremented during reservation creation.
                    } else {
                        // Check general catalog availability
                        if (book.getAvailableCopies() <= 0) {
                            logger.warn("Borrow request rejected: Book ID {} has zero available copies.", bookId);
                            throw new BookUnavailableException("No copies available. Join the waitlist to queue for next returned copy.");
                        }
                        // Decrement inventory stock
                        book.decreaseAvailableCopies();
                        bookDAO.update(book);
                    }

                    // 6. Create loan transaction record
                    BorrowTransaction transaction = new BorrowTransaction.Builder()
                            .user(user)
                            .book(book)
                            .borrowDate(LocalDate.now())
                            .dueDate(LocalDate.now().plusDays(14))
                            .status(TransactionStatus.ISSUED)
                            .renewalCount(0)
                            .build();

                    BorrowTransaction saved = borrowTransactionDAO.save(transaction);
                    auditService.log(user, "BORROW", "Borrowed book: " + book.getTitle() + " (Transaction ID: " + saved.getId() + ")");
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
    public BorrowTransaction returnBook(Long transactionId) {
        logger.info("Service request: Process book return transaction ID: {}", transactionId);
        Validator.validateId(transactionId, "Transaction ID");
        
        BorrowTransaction tempTx = borrowTransactionDAO.findById(transactionId)
                .orElseThrow(() -> new EntityNotFoundException("Transaction ID " + transactionId + " was not found."));
        
        Long userId = tempTx.getUser().getId();
        Long bookId = tempTx.getBook().getId();
        
        ReentrantLock userLock = getUserLock(userId);
        ReentrantLock bookLock = getBookLock(bookId);
        
        userLock.lock();
        try {
            bookLock.lock();
            try {
                return TransactionManager.execute(() -> {
                    BorrowTransaction transaction = borrowTransactionDAO.findById(transactionId)
                            .orElseThrow(() -> new EntityNotFoundException("Transaction ID " + transactionId + " was not found."));

                    if (transaction.getStatus() == TransactionStatus.RETURNED) {
                        throw new BusinessRuleViolationException("Transaction record is already completed.");
                    }

                    LocalDate returnDate = LocalDate.now();
                    Book book = transaction.getBook();
                    User user = transaction.getUser();

                    // 1. Process late fees if return date is past due date
                    if (returnDate.isAfter(transaction.getDueDate())) {
                        long daysOverdue = ChronoUnit.DAYS.between(transaction.getDueDate(), returnDate);
                        BigDecimal fineAmt = BigDecimal.valueOf(daysOverdue * 0.50); // $0.50 penalty fine per day late
                        
                        FinePayment fine = new FinePayment.Builder()
                                .borrowTransaction(transaction)
                                .fineAmount(fineAmt)
                                .paidAmount(BigDecimal.ZERO)
                                .paymentStatus(PaymentStatus.UNPAID)
                                .build();
                        finePaymentDAO.save(fine);
                        logger.warn("Book return is late by {} days. Created FinePayment of ${} for transaction ID {}", 
                                daysOverdue, fineAmt, transactionId);
                    }

                    // 2. Fulfill waitlist queues
                    List<WaitlistEntry> waitlist = waitlistDAO.findByBookId(book.getId());
                    if (!waitlist.isEmpty()) {
                        // Promote top waitlisted student to a pending reservation
                        WaitlistEntry nextInQueue = waitlist.get(0);
                        logger.info("Waitlist queue detected. Promoting user ID {} to pending reservation for book ID {}", 
                                nextInQueue.getUser().getId(), book.getId());

                        // Remove user from waitlist
                        waitlistDAO.removeUserFromWaitlist(nextInQueue.getUser().getId(), book.getId());

                        // Create reservation hold (book stock copy stays reserved, available_copies does not increase)
                        Reservation reservation = new Reservation.Builder()
                                .user(nextInQueue.getUser())
                                .book(book)
                                .reservationDate(LocalDateTime.now())
                                .expiryDate(LocalDateTime.now().plusDays(3))
                                .status(ReservationStatus.PENDING)
                                .build();
                        reservationDAO.save(reservation);
                    } else {
                        // No waitlist. Reclaim copy back to database catalog inventory
                        book.increaseAvailableCopies();
                        bookDAO.update(book);
                    }

                    // 3. Finalize transaction record
                    BorrowTransaction updatedTransaction = new BorrowTransaction.Builder()
                            .id(transaction.getId())
                            .user(user)
                            .book(book)
                            .borrowDate(transaction.getBorrowDate())
                            .dueDate(transaction.getDueDate())
                            .returnDate(returnDate)
                            .status(TransactionStatus.RETURNED)
                            .renewalCount(transaction.getRenewalCount())
                            .build();

                    BorrowTransaction completed = borrowTransactionDAO.update(updatedTransaction);
                    auditService.log(user, "RETURN", "Returned book: " + book.getTitle() + " (Transaction ID: " + completed.getId() + ")");
                    return completed;
                });
            } finally {
                bookLock.unlock();
            }
        } finally {
            userLock.unlock();
        }
    }

    @Override
    public BorrowTransaction renewLoan(Long transactionId) {
        logger.info("Service request: Renew loan transaction ID: {}", transactionId);
        Validator.validateId(transactionId, "Transaction ID");
        
        BorrowTransaction tempTx = borrowTransactionDAO.findById(transactionId)
                .orElseThrow(() -> new EntityNotFoundException("Transaction ID " + transactionId + " was not found."));
        
        Long userId = tempTx.getUser().getId();
        Long bookId = tempTx.getBook().getId();
        
        ReentrantLock userLock = getUserLock(userId);
        ReentrantLock bookLock = getBookLock(bookId);
        
        userLock.lock();
        try {
            bookLock.lock();
            try {
                return TransactionManager.execute(() -> {
                    BorrowTransaction transaction = borrowTransactionDAO.findById(transactionId)
                            .orElseThrow(() -> new EntityNotFoundException("Transaction ID " + transactionId + " was not found."));

                    if (transaction.getStatus() != TransactionStatus.ISSUED) {
                        throw new BusinessRuleViolationException("Cannot renew a returned or overdue borrow transaction.");
                    }

                    if (transaction.getRenewalCount() >= 3) {
                        logger.warn("Renewal rejected: loan ID {} reached maximum renewal count (3).", transactionId);
                        throw new BusinessRuleViolationException("Maximum renewal limit of 3 reached.");
                    }

                    // Check if another student is waitlisted for this book title
                    List<WaitlistEntry> waitlist = waitlistDAO.findByBookId(transaction.getBook().getId());
                    if (!waitlist.isEmpty()) {
                        logger.warn("Renewal rejected: Book ID {} has waitlist queue.", transaction.getBook().getId());
                        throw new BusinessRuleViolationException("Cannot renew. Other users are waiting in the queue for this book.");
                    }

                    LocalDate newDue = transaction.getDueDate().plusDays(14);
                    int newRenewCount = transaction.getRenewalCount() + 1;

                    BorrowTransaction renewed = new BorrowTransaction.Builder()
                            .id(transaction.getId())
                            .user(transaction.getUser())
                            .book(transaction.getBook())
                            .borrowDate(transaction.getBorrowDate())
                            .dueDate(newDue)
                            .status(transaction.getStatus())
                            .renewalCount(newRenewCount)
                            .build();

                    BorrowTransaction updated = borrowTransactionDAO.update(renewed);
                    auditService.log(transaction.getUser(), "RENEW", 
                            "Renewed book loan: " + transaction.getBook().getTitle() + " (New due date: " + newDue + ")");
                    return updated;
                });
            } finally {
                bookLock.unlock();
            }
        } finally {
            userLock.unlock();
        }
    }

    @Override
    public FinePayment calculateFine(Long transactionId) {
        logger.debug("Request: Calculate late penalty for transaction ID: {}", transactionId);
        Validator.validateId(transactionId, "Transaction ID");
        
        BorrowTransaction transaction = borrowTransactionDAO.findById(transactionId)
                .orElseThrow(() -> new EntityNotFoundException("Transaction ID " + transactionId + " was not found."));

        if (transaction.getStatus() == TransactionStatus.RETURNED) {
            return finePaymentDAO.findByTransactionId(transactionId).orElse(null);
        }

        LocalDate evaluationDate = LocalDate.now();
        if (evaluationDate.isAfter(transaction.getDueDate())) {
            long days = ChronoUnit.DAYS.between(transaction.getDueDate(), evaluationDate);
            BigDecimal fineAmt = BigDecimal.valueOf(days * 0.50);
            return new FinePayment.Builder()
                    .borrowTransaction(transaction)
                    .fineAmount(fineAmt)
                    .paidAmount(BigDecimal.ZERO)
                    .paymentStatus(PaymentStatus.UNPAID)
                    .build();
        }
        return null;
    }

    @Override
    public void payFine(Long transactionId, BigDecimal amount) {
        logger.info("Service request: Pay fine amount {} for transaction ID {}", amount, transactionId);
        Validator.validateId(transactionId, "Transaction ID");
        Objects.requireNonNull(amount, "Payment amount cannot be null.");
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleViolationException("Payment amount must be greater than zero.");
        }
        
        BorrowTransaction tempTx = borrowTransactionDAO.findById(transactionId)
                .orElseThrow(() -> new EntityNotFoundException("Transaction ID " + transactionId + " was not found."));
        
        Long userId = tempTx.getUser().getId();
        Long bookId = tempTx.getBook().getId();
        
        ReentrantLock userLock = getUserLock(userId);
        ReentrantLock bookLock = getBookLock(bookId);
        
        userLock.lock();
        try {
            bookLock.lock();
            try {
                TransactionManager.execute(() -> {
                    FinePayment fine = finePaymentDAO.findByTransactionId(transactionId)
                            .orElseThrow(() -> new EntityNotFoundException("Fine payment record not found for transaction ID " + transactionId));

                    if (fine.getPaymentStatus() == PaymentStatus.PAID) {
                        throw new BusinessRuleViolationException("This late return fine is already paid.");
                    }

                    BigDecimal newPaid = fine.getPaidAmount().add(amount);
                    if (newPaid.compareTo(fine.getFineAmount()) > 0) {
                        throw new BusinessRuleViolationException("Payment amount exceeds outstanding fine balance.");
                    }

                    PaymentStatus status = newPaid.compareTo(fine.getFineAmount()) == 0 ? PaymentStatus.PAID : PaymentStatus.PARTIALLY_PAID;
                    LocalDateTime paidAt = status == PaymentStatus.PAID ? LocalDateTime.now() : null;

                    FinePayment updatedFine = new FinePayment.Builder()
                            .id(fine.getId())
                            .borrowTransaction(fine.getBorrowTransaction())
                            .fineAmount(fine.getFineAmount())
                            .paidAmount(newPaid)
                            .paymentStatus(status)
                            .paidAt(paidAt)
                            .build();

                    finePaymentDAO.update(updatedFine);
                    auditService.log(fine.getBorrowTransaction().getUser(), "PAY_FINE", 
                            "Paid fine amount: $" + amount + " (Status: " + status + ")");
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
    public List<BorrowTransaction> getActiveLoansByUserId(Long userId) {
        logger.debug("Retrieving active loans for User ID: {}", userId);
        Validator.validateId(userId, "User ID");
        return borrowTransactionDAO.findActiveByUserId(userId);
    }
}
