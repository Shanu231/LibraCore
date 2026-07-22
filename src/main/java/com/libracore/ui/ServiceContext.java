package com.libracore.ui;

import com.libracore.dao.*;
import com.libracore.dao.impl.*;
import com.libracore.security.*;
import com.libracore.service.*;
import com.libracore.service.impl.*;

/**
 * Enterprise Service Registry performing manual Dependency Injection (IoC)
 * on application startup, aligning resource lifetimes.
 */
public final class ServiceContext {

    private final BookDAO bookDAO;
    private final CategoryDAO categoryDAO;
    private final UserDAO userDAO;
    private final BorrowTransactionDAO borrowTransactionDAO;
    private final ReservationDAO reservationDAO;
    private final WaitlistDAO waitlistDAO;
    private final FinePaymentDAO finePaymentDAO;
    private final AuditLogDAO auditLogDAO;

    private final AuditService auditService;
    private final CategoryService categoryService;
    private final BookService bookService;
    private final UserService userService;
    private final WaitlistService waitlistService;
    private final ReservationService reservationService;
    private final BorrowService borrowService;
    private final ReportService reportService;

    private final LoginAttemptService loginAttemptService;
    private final AuthenticationService authenticationService;
    private final AuthorizationService authorizationService;

    private ServiceContext() {
        // Instantiate DAO Layer
        this.categoryDAO = new CategoryDAOImpl();
        this.bookDAO = new BookDAOImpl();
        this.userDAO = new UserDAOImpl();
        this.borrowTransactionDAO = new BorrowTransactionDAOImpl();
        this.reservationDAO = new ReservationDAOImpl();
        this.waitlistDAO = new WaitlistDAOImpl();
        this.finePaymentDAO = new FinePaymentDAOImpl();
        this.auditLogDAO = new AuditLogDAOImpl();

        // Instantiate Security components
        this.loginAttemptService = new LoginAttemptService();

        // Instantiate Services Layer (wiring dependencies via constructors)
        this.auditService = new AuditServiceImpl(auditLogDAO);
        
        this.authenticationService = new AuthenticationServiceImpl(userDAO, loginAttemptService, auditService);
        this.authorizationService = new AuthorizationServiceImpl();

        this.categoryService = new CategoryServiceImpl(categoryDAO, bookDAO, auditService);
        this.bookService = new BookServiceImpl(bookDAO, auditService);
        this.userService = new UserServiceImpl(userDAO, auditService);
        this.waitlistService = new WaitlistServiceImpl(waitlistDAO, userDAO, bookDAO, auditService);
        this.reservationService = new ReservationServiceImpl(reservationDAO, userDAO, bookDAO, auditService);
        
        this.borrowService = new BorrowServiceImpl(
                borrowTransactionDAO, finePaymentDAO, bookDAO, userDAO, reservationDAO, waitlistDAO, auditService
        );
        
        this.reportService = new ReportServiceImpl(bookDAO, userDAO, borrowTransactionDAO, finePaymentDAO);
    }

    private static class Holder {
        private static final ServiceContext INSTANCE = new ServiceContext();
    }

    public static ServiceContext getInstance() {
        return Holder.INSTANCE;
    }

    public CategoryService getCategoryService() {
        return categoryService;
    }

    public BookService getBookService() {
        return bookService;
    }

    public UserService getUserService() {
        return userService;
    }

    public WaitlistService getWaitlistService() {
        return waitlistService;
    }

    public ReservationService getReservationService() {
        return reservationService;
    }

    public BorrowService getBorrowService() {
        return borrowService;
    }

    public ReportService getReportService() {
        return reportService;
    }

    public AuditService getAuditService() {
        return auditService;
    }

    public AuthenticationService getAuthenticationService() {
        return authenticationService;
    }

    public AuthorizationService getAuthorizationService() {
        return authorizationService;
    }
}
