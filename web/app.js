/* ============================================================================
   LIBRACORE ENTERPRISE - INTERACTIVE CONTROLLER
   Pure Vanilla Javascript application state and logic
   ============================================================================ */

document.addEventListener("DOMContentLoaded", () => {
    
    // ==========================================
    // 1. DATA INITIALIZATION & LOCAL STORAGE SEED
    // ==========================================

    const DEFAULT_CATEGORIES = [
        { id: 1, name: "Computer Science", description: "Technical literature regarding programming, systems engineering, networks, and algorithms." },
        { id: 2, name: "Mathematics", description: "Calculus, discrete mathematics, linear algebra, and statistical models." },
        { id: 3, name: "Fiction", description: "Classic and contemporary narrative works of imagination." },
        { id: 4, name: "Biography", description: "Detailed accounts of a person's life written by someone else." }
    ];

    const DEFAULT_USERS = [
        { id: 1, fullName: "System Administrator", username: "admin", passwordHash: "admin123", email: "admin@libracore.com", role: "ADMIN", status: "ACTIVE" },
        { id: 2, fullName: "Alex Librarian", username: "librarian_alex", passwordHash: "lib123", email: "alex@libracore.com", role: "LIBRARIAN", status: "ACTIVE" },
        { id: 3, fullName: "John Doe", username: "student_john", passwordHash: "stu123", email: "john.doe@student.com", role: "STUDENT", status: "ACTIVE" },
        { id: 4, fullName: "Jane Doe", username: "student_jane", passwordHash: "stu123", email: "jane.doe@student.com", role: "STUDENT", status: "ACTIVE" }
    ];

    const DEFAULT_BOOKS = [
        { id: 1, title: "Introduction to Algorithms", isbn: "9780262033848", author: "Thomas H. Cormen", categoryId: 1, totalCopies: 5, availableCopies: 5 },
        { id: 2, title: "Clean Code", isbn: "9780132350884", author: "Robert C. Martin", categoryId: 1, totalCopies: 3, availableCopies: 2 },
        { id: 3, title: "Design Patterns", isbn: "9780201633610", author: "Erich Gamma", categoryId: 1, totalCopies: 2, availableCopies: 2 },
        { id: 4, title: "Calculus: Early Transcendentals", isbn: "9781337624183", author: "James Stewart", categoryId: 2, totalCopies: 4, availableCopies: 4 },
        { id: 5, title: "The Great Gatsby", isbn: "9780743273565", author: "F. Scott Fitzgerald", categoryId: 3, totalCopies: 3, availableCopies: 3 },
        { id: 6, title: "Steve Jobs", isbn: "9781451648539", author: "Walter Isaacson", categoryId: 4, totalCopies: 2, availableCopies: 1 }
    ];

    const DEFAULT_TRANSACTIONS = [
        { id: 1, userId: 3, bookId: 2, borrowDate: "2026-07-01", dueDate: "2026-07-15", returnDate: null, status: "OVERDUE", renewalCount: 0 },
        { id: 2, userId: 4, bookId: 6, borrowDate: "2026-07-10", dueDate: "2026-07-24", returnDate: null, status: "ISSUED", renewalCount: 0 }
    ];

    const DEFAULT_FINES = [
        { id: 1, transactionId: 1, fineAmount: 3.50, paidAmount: 0.00, paymentStatus: "UNPAID", paidAt: null }
    ];

    const DEFAULT_AUDIT_LOGS = [
        { id: 1, userId: 1, action: "SYSTEM_INITIALIZATION", details: "LibraCore Enterprise database schema seeded with default entities.", createdAt: "2026-07-22T10:00:00.000Z" },
        { id: 2, userId: 3, action: "BORROW_STATUS_CHANGE", details: "Transaction ID 1 marked as OVERDUE due to elapsed borrow limits.", createdAt: "2026-07-22T12:30:00.000Z" }
    ];

    // Local Storage Helpers
    const getStore = (key, defaultVal) => {
        const val = localStorage.getItem(key);
        if (!val) {
            localStorage.setItem(key, JSON.stringify(defaultVal));
            return defaultVal;
        }
        return JSON.parse(val);
    };

    const setStore = (key, val) => {
        localStorage.setItem(key, JSON.stringify(val));
    };

    // Load State from LocalStorage
    let categories = getStore("lc_categories", DEFAULT_CATEGORIES);
    let books = getStore("lc_books", DEFAULT_BOOKS);
    let users = getStore("lc_users", DEFAULT_USERS);
    let transactions = getStore("lc_transactions", DEFAULT_TRANSACTIONS);
    let fines = getStore("lc_fines", DEFAULT_FINES);
    let auditLogs = getStore("lc_audit_logs", DEFAULT_AUDIT_LOGS);
    let waitlists = getStore("lc_waitlists", []);

    // Session State
    let currentUser = null;

    // View tracking
    let currentActiveTab = "";

    // ==========================================
    // 2. DOM ELEMENTS CACHE
    // ==========================================

    const elements = {
        toastContainer: document.getElementById("toast-container"),
        
        // Screens
        loginScreen: document.getElementById("login-screen"),
        mainShell: document.getElementById("main-shell"),
        
        // Forms
        loginForm: document.getElementById("login-form"),
        registerUserForm: document.getElementById("register-user-form"),
        issueBookForm: document.getElementById("issue-book-form"),
        bookForm: document.getElementById("book-form"),
        paymentForm: document.getElementById("payment-form"),

        // Inputs
        loginUsername: document.getElementById("login-username"),
        loginPassword: document.getElementById("login-password"),
        loginRole: document.getElementById("login-role"),
        
        // Shell header/sidebar
        shellUserRole: document.getElementById("shell-user-role"),
        shellUserFullname: document.getElementById("shell-user-fullname"),
        shellUserEmail: document.getElementById("shell-user-email"),
        shellAvatar: document.getElementById("shell-avatar"),
        sidebarNav: document.getElementById("sidebar-nav"),
        currentViewTitle: document.getElementById("current-view-title"),
        currentViewSubtitle: document.getElementById("current-view-subtitle"),
        logoutBtn: document.getElementById("logout-btn"),
        liveClock: document.getElementById("live-clock"),

        // Stats Dashboard
        statTotalBooks: document.getElementById("stat-total-books"),
        statTotalUsers: document.getElementById("stat-total-users"),
        statActiveLoans: document.getElementById("stat-active-loans"),
        statFinesCollected: document.getElementById("stat-fines-collected"),
        statOutstandingFines: document.getElementById("stat-outstanding-fines"),
        dashboardRecentTxs: document.getElementById("dashboard-recent-txs").querySelector("tbody"),
        dashboardPopularBooks: document.getElementById("dashboard-popular-books"),

        // Book Inventory
        libBookSearch: document.getElementById("lib-book-search"),
        libBookFilterCategory: document.getElementById("lib-book-filter-category"),
        openAddBookModalBtn: document.getElementById("open-add-book-modal-btn"),
        libBooksTable: document.getElementById("lib-books-table").querySelector("tbody"),

        // User Management
        libUsersTable: document.getElementById("lib-users-table").querySelector("tbody"),

        // Transactions Desk
        issueUserId: document.getElementById("issue-user-id"),
        issueBookId: document.getElementById("issue-book-id"),
        libTransactionsTable: document.getElementById("lib-transactions-table").querySelector("tbody"),

        // Audit Logs
        auditLogsFeed: document.getElementById("audit-logs-feed"),
        clearAuditLogsBtn: document.getElementById("clear-audit-logs-btn"),

        // Student Views
        studentBookSearch: document.getElementById("student-book-search"),
        studentBookFilterCategory: document.getElementById("student-book-filter-category"),
        studentCatalogGrid: document.getElementById("student-catalog-grid"),
        studentLoansTable: document.getElementById("student-loans-table").querySelector("tbody"),
        studentWaitlistTable: document.getElementById("student-waitlist-table").querySelector("tbody"),
        studentFineSum: document.getElementById("student-fine-sum"),
        studentPayFinesBtn: document.getElementById("student-pay-fines-btn"),
        studentFinesHistoryTable: document.getElementById("student-fines-history-table").querySelector("tbody"),

        // Modals
        modalOverlay: document.getElementById("modal-overlay"),
        bookModal: document.getElementById("book-modal"),
        bookModalTitle: document.getElementById("book-modal-title"),
        closeBookModal: document.getElementById("close-book-modal"),
        cancelBookModal: document.getElementById("cancel-book-modal"),
        paymentModal: document.getElementById("payment-modal"),
        paymentDueDisplay: document.getElementById("payment-due-display"),
        closePaymentModal: document.getElementById("close-payment-modal"),
        cancelPaymentModal: document.getElementById("cancel-payment-modal"),
        confirmPaymentBtn: document.getElementById("confirm-payment-btn")
    };

    // ==========================================
    // 3. TOAST ENGINE
    // ==========================================

    function showToast(title, message, type = "info") {
        const toast = document.createElement("div");
        toast.className = `toast ${type}`;
        
        let icon = "info";
        if (type === "success") icon = "check-circle";
        if (type === "warning") icon = "alert-triangle";
        if (type === "danger") icon = "shield-alert";

        toast.innerHTML = `
            <i data-lucide="${icon}" class="toast-icon"></i>
            <div class="toast-content">
                <div class="toast-title">${title}</div>
                <div class="toast-message">${message}</div>
            </div>
        `;
        
        elements.toastContainer.appendChild(toast);
        lucide.createIcons();

        // Auto remove after 4.5 seconds
        setTimeout(() => {
            toast.classList.add("removing");
            setTimeout(() => {
                toast.remove();
            }, 300);
        }, 4500);
    }

    // ==========================================
    // 4. GENERAL UTILITIES
    // ==========================================

    // Live clock refresh
    function updateClock() {
        const now = new Date();
        elements.liveClock.textContent = now.toTimeString().split(' ')[0];
    }
    setInterval(updateClock, 1000);
    updateClock();

    // Get formatted Date strings
    function getTodayString() {
        const d = new Date();
        return d.toISOString().split('T')[0];
    }

    function addDays(dateStr, days) {
        const d = new Date(dateStr);
        d.setDate(d.getDate() + days);
        return d.toISOString().split('T')[0];
    }

    // Days difference
    function daysDiff(date1Str, date2Str) {
        const d1 = new Date(date1Str);
        const d2 = new Date(date2Str);
        const diffTime = d1 - d2;
        return Math.ceil(diffTime / (1000 * 60 * 60 * 24));
    }

    // Generate Initials
    function getInitials(name) {
        if (!name) return "??";
        return name.split(" ").map(n => n[0]).join("").toUpperCase().substring(0, 2);
    }

    // Log to Audit Log
    function addAuditLog(action, details, userId = null) {
        const newLog = {
            id: auditLogs.length > 0 ? Math.max(...auditLogs.map(l => l.id)) + 1 : 1,
            userId: userId || (currentUser ? currentUser.id : null),
            action: action,
            details: details,
            createdAt: new Date().toISOString()
        };
        auditLogs.unshift(newLog);
        setStore("lc_audit_logs", auditLogs);
    }

    // ==========================================
    // 5. DATA STATE CALCULATIONS
    // ==========================================

    // Dynamically calculate and update fine values before UI renders
    function refreshFinesAndOverdues() {
        const today = getTodayString();
        let stateChanged = false;

        transactions.forEach(tx => {
            if (tx.returnDate === null) {
                // If it is issued and overdue
                if (tx.dueDate < today) {
                    if (tx.status !== "OVERDUE") {
                        tx.status = "OVERDUE";
                        addAuditLog("BORROW_STATUS_CHANGE", `Transaction ID ${tx.id} automatically marked OVERDUE.`);
                        stateChanged = true;
                    }

                    // Calculate fine: $0.50 per day overdue
                    const delay = daysDiff(today, tx.dueDate);
                    const fineAmount = parseFloat((delay * 0.50).toFixed(2));

                    // Check if fine record exists
                    let fine = fines.find(f => f.transactionId === tx.id);
                    if (!fine) {
                        fine = {
                            id: fines.length > 0 ? Math.max(...fines.map(f => f.id)) + 1 : 1,
                            transactionId: tx.id,
                            fineAmount: fineAmount,
                            paidAmount: 0.00,
                            paymentStatus: "UNPAID",
                            paidAt: null
                        };
                        fines.push(fine);
                        stateChanged = true;
                    } else {
                        if (fine.fineAmount !== fineAmount && fine.paymentStatus !== "PAID") {
                            fine.fineAmount = fineAmount;
                            stateChanged = true;
                        }
                    }
                }
            }
        });

        if (stateChanged) {
            setStore("lc_transactions", transactions);
            setStore("lc_fines", fines);
        }
    }

    // ==========================================
    // 6. ROUTING & TAB NAVIGATION
    // ==========================================

    // Sidebar navigation structures by Role
    const NAV_ITEMS = {
        ADMIN: [
            { id: "lib-dashboard", label: "Dashboard", icon: "layout-dashboard", title: "Dashboard Overview", subtitle: "Real-time library statistics, audit metrics, and database details." },
            { id: "lib-books", label: "Book Inventory", icon: "book-open", title: "Book Repository", subtitle: "Manage catalogs, titles, ISBN records, and physical book quantities." },
            { id: "lib-users", label: "User Accounts", icon: "users", title: "Account Directory", subtitle: "Register new students, update access profiles, and manage status logs." },
            { id: "lib-transactions", label: "Transaction Desk", icon: "repeat", title: "Circulation Desk", subtitle: "Process physical book loans, record returns, and invoice late fees." },
            { id: "lib-audit", label: "Audit Logs", icon: "shield-alert", title: "Security Auditing", subtitle: "Trace system transactions, administrator actions, and user security footprints." }
        ],
        LIBRARIAN: [
            { id: "lib-dashboard", label: "Dashboard", icon: "layout-dashboard", title: "Dashboard Overview", subtitle: "Real-time library statistics, audit metrics, and database details." },
            { id: "lib-books", label: "Book Inventory", icon: "book-open", title: "Book Repository", subtitle: "Manage catalogs, titles, ISBN records, and physical book quantities." },
            { id: "lib-users", label: "User Accounts", icon: "users", title: "Account Directory", subtitle: "Register new students, update access profiles, and manage status logs." },
            { id: "lib-transactions", label: "Transaction Desk", icon: "repeat", title: "Circulation Desk", subtitle: "Process physical book loans, record returns, and invoice late fees." },
            { id: "lib-audit", label: "Audit Logs", icon: "shield-alert", title: "Security Auditing", subtitle: "Trace system transactions, administrator actions, and user security footprints." }
        ],
        STUDENT: [
            { id: "student-books", label: "Browse Catalog", icon: "library", title: "Library Catalog", subtitle: "Search for books, check real-time stock levels, and place reservations." },
            { id: "student-loans", label: "My Borrowings", icon: "book-open", title: "Active Loans & Returns", subtitle: "Track borrowed publications, inspect due dates, and request extensions." },
            { id: "student-waitlist", label: "Reservations & Waitlist", icon: "list-ordered", title: "Holds Management", subtitle: "Monitor active waitlist queues and book reservation status levels." },
            { id: "student-fines", label: "Fines & Payments", icon: "dollar-sign", title: "Invoiced Fines & Fees", subtitle: "Review accrued fine balances, invoice history, and settle outstanding balances." }
        ]
    };

    function renderSidebar() {
        const navList = NAV_ITEMS[currentUser.role];
        elements.sidebarNav.innerHTML = "";
        
        navList.forEach(item => {
            const navBtn = document.createElement("button");
            navBtn.className = "nav-item";
            navBtn.dataset.view = item.id;
            navBtn.innerHTML = `
                <i data-lucide="${item.icon}"></i>
                <span>${item.label}</span>
            `;
            
            navBtn.addEventListener("click", () => switchTab(item.id));
            elements.sidebarNav.appendChild(navBtn);
        });

        lucide.createIcons();
    }

    function switchTab(viewId) {
        // Toggle Nav active styling
        const navItems = elements.sidebarNav.querySelectorAll(".nav-item");
        navItems.forEach(item => {
            if (item.dataset.view === viewId) {
                item.classList.add("active");
            } else {
                item.classList.remove("active");
            }
        });

        // Hide all sub views
        const subViews = document.querySelectorAll(".sub-view");
        subViews.forEach(view => {
            view.classList.remove("active");
        });

        // Show targets
        const targetView = document.getElementById(`view-${viewId}`);
        if (targetView) {
            targetView.classList.add("active");
        }

        // Set Top Nav text
        const currentNavDetails = NAV_ITEMS[currentUser.role].find(item => item.id === viewId);
        if (currentNavDetails) {
            elements.currentViewTitle.textContent = currentNavDetails.title;
            elements.currentViewSubtitle.textContent = currentNavDetails.subtitle;
        }

        currentActiveTab = viewId;
        
        // Refresh specific view data
        renderViewData(viewId);
    }

    // Refresh display details depending on active view
    function renderViewData(viewId) {
        refreshFinesAndOverdues();
        
        switch (viewId) {
            case "lib-dashboard":
                renderDashboardStats();
                break;
            case "lib-books":
                renderBooksTable();
                break;
            case "lib-users":
                renderUsersTable();
                break;
            case "lib-transactions":
                renderTransactionsTable();
                populateTransactionDropdowns();
                break;
            case "lib-audit":
                renderAuditLogs();
                break;
            case "student-books":
                renderStudentCatalog();
                break;
            case "student-loans":
                renderStudentLoans();
                break;
            case "student-waitlist":
                renderStudentWaitlist();
                break;
            case "student-fines":
                renderStudentFines();
                break;
        }
    }

    // ==========================================
    // 7. VIEW RENDERING UTILITIES
    // ==========================================

    // --- VIEW: LIBRARIAN DASHBOARD ---
    function renderDashboardStats() {
        // 1. Calculations
        const totalBookCount = books.reduce((sum, b) => sum + b.totalCopies, 0);
        const totalUserCount = users.length;
        const activeLoanCount = transactions.filter(t => t.returnDate === null).length;
        
        const totalFinesCol = fines
            .filter(f => f.paymentStatus === "PAID")
            .reduce((sum, f) => sum + f.paidAmount, 0);
            
        const totalOutstanding = fines
            .filter(f => f.paymentStatus !== "PAID")
            .reduce((sum, f) => sum + (f.fineAmount - f.paidAmount), 0);

        // Update indicators
        elements.statTotalBooks.textContent = totalBookCount;
        elements.statTotalUsers.textContent = totalUserCount;
        elements.statActiveLoans.textContent = activeLoanCount;
        elements.statFinesCollected.textContent = `$${totalFinesCol.toFixed(2)}`;
        elements.statOutstandingFines.textContent = `$${totalOutstanding.toFixed(2)}`;

        // 2. Recent Transactions (last 5)
        elements.dashboardRecentTxs.innerHTML = "";
        const activeTxs = [...transactions]
            .sort((a,b) => b.id - a.id)
            .slice(0, 5);

        if (activeTxs.length === 0) {
            elements.dashboardRecentTxs.innerHTML = `<tr><td colspan="4" class="text-center text-muted">No circulation records found.</td></tr>`;
        } else {
            activeTxs.forEach(tx => {
                const user = users.find(u => u.id === tx.userId);
                const book = books.find(b => b.id === tx.bookId);
                
                let statusBadge = "";
                if (tx.returnDate) {
                    statusBadge = `<span class="badge badge-success">Returned</span>`;
                } else if (tx.status === "OVERDUE") {
                    statusBadge = `<span class="badge badge-danger">Overdue</span>`;
                } else {
                    statusBadge = `<span class="badge badge-info">Issued</span>`;
                }

                const tr = document.createElement("tr");
                tr.innerHTML = `
                    <td><strong>${user ? user.fullName : "Unknown User"}</strong> <div class="text-muted" style="font-size: 0.75rem;">@${user ? user.username : ""}</div></td>
                    <td>${book ? book.title : "Deleted Book"}</td>
                    <td class="font-mono">${tx.dueDate}</td>
                    <td>${statusBadge}</td>
                `;
                elements.dashboardRecentTxs.appendChild(tr);
            });
        }

        // 3. Popular Books
        elements.dashboardPopularBooks.innerHTML = "";
        // Calculate borrow counts
        const borrowCounts = {};
        transactions.forEach(t => {
            borrowCounts[t.bookId] = (borrowCounts[t.bookId] || 0) + 1;
        });

        const popular = [...books]
            .map(b => ({ ...b, borrows: borrowCounts[b.id] || 0 }))
            .sort((a,b) => b.borrows - a.borrows)
            .slice(0, 4);

        popular.forEach((b, index) => {
            const cat = categories.find(c => c.id === b.categoryId);
            const item = document.createElement("div");
            item.className = "popular-book-item";
            item.innerHTML = `
                <div class="book-rank">${index + 1}</div>
                <div class="book-details">
                    <div class="book-title-small">${b.title}</div>
                    <div class="book-author-small">by ${b.author} • <span class="book-tag">${cat ? cat.name : "CS"}</span></div>
                </div>
                <div class="book-borrow-stats">
                    <i data-lucide="arrow-up-right" style="width: 14px; height: 14px;"></i>
                    <span>${b.borrows} loans</span>
                </div>
            `;
            elements.dashboardPopularBooks.appendChild(item);
        });

        lucide.createIcons();
    }

    // --- VIEW: BOOK INVENTORY (LIBRARIAN) ---
    function renderBooksTable() {
        const query = elements.libBookSearch.value.toLowerCase().trim();
        const catFilter = elements.libBookFilterCategory.value;
        elements.libBooksTable.innerHTML = "";

        const filtered = books.filter(b => {
            const matchesQuery = b.title.toLowerCase().includes(query) || 
                                 b.author.toLowerCase().includes(query) || 
                                 b.isbn.includes(query);
            const matchesCat = catFilter === "" || b.categoryId == catFilter;
            return matchesQuery && matchesCat;
        });

        if (filtered.length === 0) {
            elements.libBooksTable.innerHTML = `<tr><td colspan="6" class="text-center text-muted">No books matching search parameters.</td></tr>`;
            return;
        }

        filtered.forEach(b => {
            const cat = categories.find(c => c.id === b.categoryId);
            
            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td class="font-mono text-secondary">${b.isbn}</td>
                <td><strong>${b.title}</strong></td>
                <td>${b.author}</td>
                <td><span class="book-tag">${cat ? cat.name : "N/A"}</span></td>
                <td>
                    <span class="${b.availableCopies === 0 ? 'text-danger' : 'text-primary'}" style="font-weight: 700;">${b.availableCopies}</span>
                    <span class="text-muted"> / ${b.totalCopies}</span>
                </td>
                <td>
                    <div class="filter-group">
                        <button class="btn btn-sm btn-outline btn-edit-book" data-id="${b.id}" title="Edit Quantities">
                            <i data-lucide="edit-3" style="width: 14px; height: 14px;"></i>
                        </button>
                        <button class="btn btn-sm btn-outline btn-delete-book btn-danger-hover" data-id="${b.id}" title="Remove Book">
                            <i data-lucide="trash" style="width: 14px; height: 14px;"></i>
                        </button>
                    </div>
                </td>
            `;

            // Delete action
            tr.querySelector(".btn-delete-book").addEventListener("click", () => {
                deleteBook(b.id);
            });

            // Edit Action
            tr.querySelector(".btn-edit-book").addEventListener("click", () => {
                openEditBookModal(b);
            });

            elements.libBooksTable.appendChild(tr);
        });

        lucide.createIcons();
    }

    // Category options population
    function populateCategoryDropdowns() {
        const html = `<option value="">All Categories</option>` + 
            categories.map(c => `<option value="${c.id}">${c.name}</option>`).join("");
        
        elements.libBookFilterCategory.innerHTML = html;
        elements.studentBookFilterCategory.innerHTML = html.replace("All Categories", "All Genres");
        
        // Form category options
        const formSelect = document.getElementById("book-category");
        formSelect.innerHTML = categories.map(c => `<option value="${c.id}">${c.name}</option>`).join("");
    }

    // --- VIEW: USER ACCOUNTS (LIBRARIAN) ---
    function renderUsersTable() {
        elements.libUsersTable.innerHTML = "";

        users.forEach(u => {
            const tr = document.createElement("tr");
            
            let statusBadge = u.status === "ACTIVE" 
                ? `<span class="badge badge-success">Active</span>`
                : `<span class="badge badge-danger">Suspended</span>`;

            let toggleLabel = u.status === "ACTIVE" ? "Suspend" : "Activate";
            let toggleBtnClass = u.status === "ACTIVE" ? "btn-danger" : "btn-success";
            let btnIcon = u.status === "ACTIVE" ? "user-x" : "user-check";

            tr.innerHTML = `
                <td>
                    <div style="display: flex; align-items: center; gap: 12px;">
                        <div class="user-avatar" style="width: 32px; height: 32px; font-size: 0.75rem;">${getInitials(u.fullName)}</div>
                        <div>
                            <strong>${u.fullName}</strong>
                            <div class="text-muted" style="font-size: 0.75rem;">@${u.username} • ${u.email}</div>
                        </div>
                    </div>
                </td>
                <td><span class="role-badge">${u.role}</span></td>
                <td>${statusBadge}</td>
                <td>
                    ${u.id === currentUser.id ? `<span class="text-muted" style="font-size: 0.8rem;">Current Account</span>` : `
                        <button class="btn btn-sm ${toggleBtnClass} btn-toggle-status" data-id="${u.id}">
                            <i data-lucide="${btnIcon}" style="width: 14px; height: 14px;"></i> ${toggleLabel}
                        </button>
                    `}
                </td>
            `;

            if (u.id !== currentUser.id) {
                tr.querySelector(".btn-toggle-status").addEventListener("click", () => {
                    toggleUserStatus(u.id);
                });
            }

            elements.libUsersTable.appendChild(tr);
        });

        lucide.createIcons();
    }

    // --- VIEW: TRANSACTION DESK (LIBRARIAN) ---
    function populateTransactionDropdowns() {
        // Active student directories
        const eligibleUsers = users.filter(u => u.status === "ACTIVE" && u.role === "STUDENT");
        elements.issueUserId.innerHTML = `<option value="">Choose User...</option>` + 
            eligibleUsers.map(u => `<option value="${u.id}">${u.fullName} (@${u.username})</option>`).join("");

        // Available books
        const availableBooks = books.filter(b => b.availableCopies > 0);
        elements.issueBookId.innerHTML = `<option value="">Choose Book...</option>` + 
            availableBooks.map(b => `<option value="${b.id}">${b.title} [Avail: ${b.availableCopies}]</option>`).join("");
    }

    function renderTransactionsTable() {
        elements.libTransactionsTable.innerHTML = "";

        const list = [...transactions].sort((a,b) => b.id - a.id);

        if (list.length === 0) {
            elements.libTransactionsTable.innerHTML = `<tr><td colspan="5" class="text-center text-muted">No circulation records found.</td></tr>`;
            return;
        }

        list.forEach(tx => {
            const user = users.find(u => u.id === tx.userId);
            const book = books.find(b => b.id === tx.bookId);
            const fine = fines.find(f => f.transactionId === tx.id);

            let statusBadge = "";
            let actionsHtml = "";

            if (tx.returnDate) {
                statusBadge = `<span class="badge badge-success">Returned</span>`;
                if (fine && fine.paymentStatus !== "PAID") {
                    actionsHtml = `
                        <button class="btn btn-sm btn-outline btn-collect-fine" data-id="${fine.id}">
                            <i data-lucide="banknote" style="width: 14px; height: 14px;"></i> Settle Fine
                        </button>
                    `;
                }
            } else if (tx.status === "OVERDUE") {
                statusBadge = `<span class="badge badge-danger">Overdue</span>`;
                actionsHtml = `
                    <div style="display:flex; gap: 8px;">
                        <button class="btn btn-sm btn-success btn-return-book" data-id="${tx.id}">
                            Return Book
                        </button>
                        ${fine && fine.paymentStatus !== "PAID" ? `
                            <button class="btn btn-sm btn-outline btn-collect-fine" data-id="${fine.id}">
                                Settle Fine
                            </button>
                        ` : ''}
                    </div>
                `;
            } else {
                statusBadge = `<span class="badge badge-info">Issued</span>`;
                actionsHtml = `
                    <button class="btn btn-sm btn-success btn-return-book" data-id="${tx.id}">
                        Return Book
                    </button>
                `;
            }

            const fineLabel = fine 
                ? `<div style="font-weight: 700;" class="${fine.paymentStatus === 'PAID' ? 'text-success' : 'text-danger'}">$${fine.fineAmount.toFixed(2)} (${fine.paymentStatus})</div>`
                : `<div class="text-muted">None</div>`;

            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td>
                    <strong>TX #${tx.id}</strong>
                    <div class="text-muted" style="font-size: 0.75rem;">${user ? user.fullName : "Unknown User"}</div>
                </td>
                <td>
                    <strong>${book ? book.title : "Deleted Book"}</strong>
                    <div class="text-muted" style="font-size: 0.75rem;">ISBN: ${book ? book.isbn : "N/A"}</div>
                </td>
                <td>
                    <div style="font-size: 0.8rem;">Borrowed: <span class="font-mono">${tx.borrowDate}</span></div>
                    <div style="font-size: 0.8rem;">Due: <span class="font-mono">${tx.dueDate}</span></div>
                    ${tx.returnDate ? `<div style="font-size: 0.8rem;" class="text-success">Returned: <span class="font-mono">${tx.returnDate}</span></div>` : ""}
                </td>
                <td>
                    <div style="margin-bottom: 6px;">${statusBadge}</div>
                    ${fineLabel}
                </td>
                <td>${actionsHtml || '<span class="text-muted">—</span>'}</td>
            `;

            if (tx.returnDate === null) {
                tr.querySelector(".btn-return-book").addEventListener("click", () => {
                    returnBook(tx.id);
                });
            }

            if (fine && fine.paymentStatus !== "PAID" && tr.querySelector(".btn-collect-fine")) {
                tr.querySelector(".btn-collect-fine").addEventListener("click", () => {
                    settleFineDirect(fine.id);
                });
            }

            elements.libTransactionsTable.appendChild(tr);
        });

        lucide.createIcons();
    }

    // --- VIEW: AUDIT LOGS (LIBRARIAN) ---
    function renderAuditLogs() {
        elements.auditLogsFeed.innerHTML = "";

        if (auditLogs.length === 0) {
            elements.auditLogsFeed.innerHTML = `<div class="text-center text-muted">No audit trails logged.</div>`;
            return;
        }

        auditLogs.forEach(l => {
            const user = users.find(u => u.id === l.userId);
            const userLabel = user ? `@${user.username}` : "SYSTEM";
            
            let itemTypeClass = "auth";
            if (l.action.includes("BOOK")) itemTypeClass = "book-add";
            if (l.action.includes("FINE")) itemTypeClass = "fine-payment";
            if (l.action.includes("STATUS_CHANGE")) itemTypeClass = "status-change";
            
            const div = document.createElement("div");
            div.className = `audit-item ${itemTypeClass}`;
            div.innerHTML = `
                <div class="audit-time">${new Date(l.createdAt).toLocaleString()}</div>
                <div class="audit-title">${l.action} <span class="text-muted" style="font-weight: 400; font-size: 0.75rem;">by ${userLabel}</span></div>
                <div class="audit-desc">${l.details}</div>
            `;
            elements.auditLogsFeed.appendChild(div);
        });
    }

    // --- VIEW: STUDENT BROWSE CATALOG ---
    function renderStudentCatalog() {
        const query = elements.studentBookSearch.value.toLowerCase().trim();
        const catFilter = elements.studentBookFilterCategory.value;
        elements.studentCatalogGrid.innerHTML = "";

        const filtered = books.filter(b => {
            const matchesQuery = b.title.toLowerCase().includes(query) || 
                                 b.author.toLowerCase().includes(query) || 
                                 b.isbn.includes(query);
            const matchesCat = catFilter === "" || b.categoryId == catFilter;
            return matchesQuery && matchesCat;
        });

        if (filtered.length === 0) {
            elements.studentCatalogGrid.innerHTML = `<div class="text-center text-muted" style="grid-column: 1/-1; padding: 40px;">No books matched your criteria.</div>`;
            return;
        }

        filtered.forEach(b => {
            const cat = categories.find(c => c.id === b.categoryId);
            
            const isAvailable = b.availableCopies > 0;
            const card = document.createElement("div");
            card.className = "catalog-card";
            
            let buttonHtml = "";
            
            // Check if user already borrowed this book
            const alreadyBorrowed = transactions.find(t => t.userId === currentUser.id && t.bookId === b.id && t.returnDate === null);
            
            if (alreadyBorrowed) {
                buttonHtml = `<button class="btn btn-outline" disabled><i data-lucide="check"></i> Already Borrowed</button>`;
            } else if (isAvailable) {
                buttonHtml = `<button class="btn btn-primary btn-student-borrow" data-id="${b.id}">Borrow Book</button>`;
            } else {
                // Check if already in waitlist
                const inWaitlist = waitlists.find(w => w.userId === currentUser.id && w.bookId === b.id);
                if (inWaitlist) {
                    buttonHtml = `<button class="btn btn-outline" disabled>On Waitlist (Pos: ${inWaitlist.queuePosition})</button>`;
                } else {
                    buttonHtml = `<button class="btn btn-warning btn-student-waitlist" data-id="${b.id}">Join Waitlist</button>`;
                }
            }

            card.innerHTML = `
                <div class="catalog-card-header">
                    <span class="book-tag">${cat ? cat.name : "Fiction"}</span>
                    <span class="badge ${isAvailable ? 'badge-success' : 'badge-danger'}">${isAvailable ? 'Available' : 'Out of Stock'}</span>
                </div>
                <h3>${b.title}</h3>
                <div class="author">by ${b.author}</div>
                <div class="meta-rows">
                    <div class="meta-row"><span>ISBN:</span> <span>${b.isbn}</span></div>
                    <div class="meta-row"><span>Stock:</span> <span>${b.availableCopies} available / ${b.totalCopies} total</span></div>
                </div>
                ${buttonHtml}
            `;

            if (isAvailable && !alreadyBorrowed) {
                card.querySelector(".btn-student-borrow").addEventListener("click", () => {
                    studentBorrowBook(b.id);
                });
            } else if (!isAvailable && !alreadyBorrowed && !waitlists.find(w => w.userId === currentUser.id && w.bookId === b.id)) {
                card.querySelector(".btn-student-waitlist").addEventListener("click", () => {
                    studentJoinWaitlist(b.id);
                });
            }

            elements.studentCatalogGrid.appendChild(card);
        });

        lucide.createIcons();
    }

    // --- VIEW: STUDENT LOANS ---
    function renderStudentLoans() {
        elements.studentLoansTable.innerHTML = "";

        const myLoans = transactions.filter(t => t.userId === currentUser.id);

        if (myLoans.length === 0) {
            elements.studentLoansTable.innerHTML = `<tr><td colspan="7" class="text-center text-muted">You have no active or historical loans.</td></tr>`;
            return;
        }

        // Sort: Active first, then by ID desc
        myLoans.sort((a,b) => {
            if (a.returnDate === null && b.returnDate !== null) return -1;
            if (a.returnDate !== null && b.returnDate === null) return 1;
            return b.id - a.id;
        });

        myLoans.forEach(tx => {
            const book = books.find(b => b.id === tx.bookId);
            const fine = fines.find(f => f.transactionId === tx.id);

            let statusBadge = "";
            let actionBtn = "—";

            if (tx.returnDate) {
                statusBadge = `<span class="badge badge-success">Returned</span>`;
            } else if (tx.status === "OVERDUE") {
                statusBadge = `<span class="badge badge-danger">Overdue</span>`;
                actionBtn = `<button class="btn btn-sm btn-success btn-return-student" data-id="${tx.id}">Return</button>`;
            } else {
                statusBadge = `<span class="badge badge-info">Issued</span>`;
                actionBtn = `<button class="btn btn-sm btn-success btn-return-student" data-id="${tx.id}">Return</button>`;
            }

            const fineAmount = fine 
                ? `$${fine.fineAmount.toFixed(2)} (${fine.paymentStatus})`
                : "$0.00";

            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td><strong>${book ? book.title : "Deleted Book"}</strong></td>
                <td>${book ? book.author : "N/A"}</td>
                <td class="font-mono">${tx.borrowDate}</td>
                <td class="font-mono">${tx.dueDate}</td>
                <td><span class="${fine && fine.paymentStatus !== 'PAID' ? 'text-danger' : 'text-secondary'}">${fineAmount}</span></td>
                <td>${statusBadge}</td>
                <td>${actionBtn}</td>
            `;

            if (tx.returnDate === null) {
                tr.querySelector(".btn-return-student").addEventListener("click", () => {
                    returnBook(tx.id);
                });
            }

            elements.studentLoansTable.appendChild(tr);
        });

        lucide.createIcons();
    }

    // --- VIEW: STUDENT RESERVATIONS / WAITLIST ---
    function renderStudentWaitlist() {
        elements.studentWaitlistTable.innerHTML = "";

        const myWaitlist = waitlists.filter(w => w.userId === currentUser.id);

        if (myWaitlist.length === 0) {
            elements.studentWaitlistTable.innerHTML = `<tr><td colspan="6" class="text-center text-muted">You are not currently waitlisted for any books.</td></tr>`;
            return;
        }

        myWaitlist.forEach(w => {
            const book = books.find(b => b.id === w.bookId);

            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td><strong>${book ? book.title : "Unknown Book"}</strong></td>
                <td class="font-mono text-secondary">${book ? book.isbn : "—"}</td>
                <td><span class="badge badge-info">Waitlist</span></td>
                <td class="font-mono">${new Date(w.joinedAt).toLocaleDateString()}</td>
                <td><span class="badge badge-warning">Queue Position: ${w.queuePosition}</span></td>
                <td>
                    <button class="btn btn-sm btn-danger btn-cancel-waitlist" data-id="${w.id}">Cancel Hold</button>
                </td>
            `;

            tr.querySelector(".btn-cancel-waitlist").addEventListener("click", () => {
                cancelWaitlist(w.id);
            });

            elements.studentWaitlistTable.appendChild(tr);
        });

        lucide.createIcons();
    }

    // --- VIEW: STUDENT FINES ---
    function renderStudentFines() {
        elements.studentFinesHistoryTable.innerHTML = "";
        
        // Sum outstanding
        const myTxs = transactions.filter(t => t.userId === currentUser.id);
        const myTxIds = myTxs.map(t => t.id);
        const myFines = fines.filter(f => myTxIds.includes(f.transactionId));

        const outstandingSum = myFines
            .filter(f => f.paymentStatus !== "PAID")
            .reduce((sum, f) => sum + (f.fineAmount - f.paidAmount), 0);

        elements.studentFineSum.textContent = `$${outstandingSum.toFixed(2)}`;

        if (outstandingSum === 0) {
            elements.studentPayFinesBtn.style.display = "none";
        } else {
            elements.studentPayFinesBtn.style.display = "inline-flex";
        }

        if (myFines.length === 0) {
            elements.studentFinesHistoryTable.innerHTML = `<tr><td colspan="6" class="text-center text-muted">No fines or fee summaries found.</td></tr>`;
            return;
        }

        myFines.sort((a,b) => b.id - a.id);

        myFines.forEach(f => {
            const tx = transactions.find(t => t.id === f.transactionId);
            const book = books.find(b => b.id === tx.bookId);

            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td class="font-mono">#${f.id}</td>
                <td>${book ? book.title : "Deleted Book"}</td>
                <td class="font-mono">$${f.fineAmount.toFixed(2)}</td>
                <td class="font-mono">$${f.paidAmount.toFixed(2)}</td>
                <td>
                    <span class="badge ${f.paymentStatus === 'PAID' ? 'badge-success' : 'badge-danger'}">
                        ${f.paymentStatus}
                    </span>
                </td>
                <td class="font-mono">${f.paidAt ? new Date(f.paidAt).toLocaleDateString() : "Pending"}</td>
            `;
            elements.studentFinesHistoryTable.appendChild(tr);
        });
    }

    // ==========================================
    // 8. DATA OPERATIONS & ACTIONS
    // ==========================================

    // Delete Book
    function deleteBook(id) {
        // Confirm there are no active loans
        const hasLoans = transactions.some(t => t.bookId === id && t.returnDate === null);
        if (hasLoans) {
            showToast("Action Aborted", "Cannot delete a book that is currently checked out.", "danger");
            return;
        }

        if (confirm("Are you sure you want to delete this book from the system? This action is permanent.")) {
            const targetBook = books.find(b => b.id === id);
            books = books.filter(b => b.id !== id);
            setStore("lc_books", books);
            
            addAuditLog("BOOK_DELETED", `Deleted book: '${targetBook ? targetBook.title : "ID: " + id}'.`);
            showToast("Success", "Book successfully removed from inventory.", "success");
            
            renderViewData(currentActiveTab);
        }
    }

    // Toggle User active state
    function toggleUserStatus(id) {
        const user = users.find(u => u.id === id);
        if (!user) return;

        const originalStatus = user.status;
        user.status = user.status === "ACTIVE" ? "SUSPENDED" : "ACTIVE";
        
        setStore("lc_users", users);
        addAuditLog("USER_STATUS_CHANGE", `User ${user.username} status updated from ${originalStatus} to ${user.status}`);
        
        showToast("Status Updated", `User ${user.fullName} is now ${user.status}.`, "success");
        renderViewData(currentActiveTab);
    }

    // Issue Book
    function issueBook(userId, bookId, days) {
        const user = users.find(u => u.id === parseInt(userId));
        const book = books.find(b => b.id === parseInt(bookId));

        if (!user || !book) return;

        if (book.availableCopies <= 0) {
            showToast("Issue Failure", "This book is currently out of stock.", "danger");
            return;
        }

        // Deduct Copy
        book.availableCopies -= 1;
        setStore("lc_books", books);

        // Add Transaction
        const newTx = {
            id: transactions.length > 0 ? Math.max(...transactions.map(t => t.id)) + 1 : 1,
            userId: user.id,
            bookId: book.id,
            borrowDate: getTodayString(),
            dueDate: addDays(getTodayString(), parseInt(days)),
            returnDate: null,
            status: "ISSUED",
            renewalCount: 0
        };

        transactions.push(newTx);
        setStore("lc_transactions", transactions);

        addAuditLog("BOOK_ISSUED", `Issued book '${book.title}' (TX: #${newTx.id}) to ${user.username} with due date ${newTx.dueDate}.`);
        showToast("Book Issued", `Successfully loaned '${book.title}' to ${user.fullName}.`, "success");

        renderViewData(currentActiveTab);
    }

    // Return Book
    function returnBook(txId) {
        const tx = transactions.find(t => t.id === txId);
        if (!tx) return;

        const book = books.find(b => b.id === tx.bookId);
        const user = users.find(u => u.id === tx.userId);

        tx.returnDate = getTodayString();
        
        // Fines calculation check
        let isOverdue = false;
        let fineMsg = "";

        if (tx.dueDate < tx.returnDate) {
            tx.status = "OVERDUE";
            isOverdue = true;

            // Make sure fine is locked
            const delay = daysDiff(tx.returnDate, tx.dueDate);
            const fineAmount = parseFloat((delay * 0.50).toFixed(2));
            
            let fine = fines.find(f => f.transactionId === tx.id);
            if (!fine) {
                fine = {
                    id: fines.length > 0 ? Math.max(...fines.map(f => f.id)) + 1 : 1,
                    transactionId: tx.id,
                    fineAmount: fineAmount,
                    paidAmount: 0.00,
                    paymentStatus: "UNPAID",
                    paidAt: null
                };
                fines.push(fine);
            } else {
                fine.fineAmount = fineAmount;
            }
            setStore("lc_fines", fines);
            fineMsg = ` Fine incurred: $${fineAmount.toFixed(2)}.`;
        } else {
            tx.status = "RETURNED";
            
            // Set fine record status to PAID if exists with 0.00
            let fine = fines.find(f => f.transactionId === tx.id);
            if (fine) {
                if (fine.fineAmount === 0.00) {
                    fine.paymentStatus = "PAID";
                    fine.paidAt = new Date().toISOString();
                }
            }
        }

        // Return copy
        if (book) {
            book.availableCopies += 1;
            if (book.availableCopies > book.totalCopies) {
                book.availableCopies = book.totalCopies;
            }
            setStore("lc_books", books);
        }

        setStore("lc_transactions", transactions);
        
        addAuditLog("BOOK_RETURNED", `Returned book '${book ? book.title : 'ID: ' + tx.bookId}' from ${user ? user.username : 'Unknown User'}. status: ${tx.status}.${fineMsg}`);
        showToast("Success", `Book returned successfully.${fineMsg}`, "success");

        // Simulate waitlist processing - Alert the first in queue
        processWaitlistQueue(tx.bookId);

        renderViewData(currentActiveTab);
    }

    // Process Waitlist Queue (assign next user or notify)
    function processWaitlistQueue(bookId) {
        const book = books.find(b => b.id === bookId);
        if (!book) return;

        const bookQueue = waitlists.filter(w => w.bookId === bookId).sort((a,b) => a.queuePosition - b.queuePosition);
        if (bookQueue.length > 0) {
            const nextInLine = bookQueue[0];
            const nextUser = users.find(u => u.id === nextInLine.userId);
            
            if (nextUser && book.availableCopies > 0) {
                // Pre-assign: We simulate auto-notifying the user
                addAuditLog("WAITLIST_NOTIFICATION", `Book '${book.title}' available. Notified first queue hold: @${nextUser.username}.`);
                showToast("Waitlist Alert", `User @${nextUser.username} has been notified that '${book.title}' is available.`, "info");
            }
        }
    }

    // Settle Fine
    function settleFineDirect(fineId) {
        const fine = fines.find(f => f.id === fineId);
        if (!fine) return;

        const tx = transactions.find(t => t.id === fine.transactionId);
        const user = users.find(u => u.id === tx.userId);

        fine.paidAmount = fine.fineAmount;
        fine.paymentStatus = "PAID";
        fine.paidAt = new Date().toISOString();

        setStore("lc_fines", fines);
        addAuditLog("FINE_PAYMENT", `Settled outstanding fine $${fine.fineAmount.toFixed(2)} for transaction ID ${tx.id} (user: @${user ? user.username : 'N/A'})`, user ? user.id : null);
        showToast("Fine Settled", `Payment of $${fine.fineAmount.toFixed(2)} approved.`, "success");

        renderViewData(currentActiveTab);
    }

    // Student Borrow direct
    function studentBorrowBook(bookId) {
        const book = books.find(b => b.id === bookId);
        if (!book || book.availableCopies <= 0) return;

        // Decrease stock
        book.availableCopies -= 1;
        setStore("lc_books", books);

        // Add Transaction
        const newTx = {
            id: transactions.length > 0 ? Math.max(...transactions.map(t => t.id)) + 1 : 1,
            userId: currentUser.id,
            bookId: book.id,
            borrowDate: getTodayString(),
            dueDate: addDays(getTodayString(), 14), // Standard 14 days loan
            returnDate: null,
            status: "ISSUED",
            renewalCount: 0
        };

        transactions.push(newTx);
        setStore("lc_transactions", transactions);

        addAuditLog("BOOK_ISSUED", `Student @${currentUser.username} checked out '${book.title}' (TX: #${newTx.id}) via Catalog.`, currentUser.id);
        showToast("Success", `Checked out '${book.title}'. Due on ${newTx.dueDate}.`, "success");

        renderViewData(currentActiveTab);
    }

    // Student Join Waitlist
    function studentJoinWaitlist(bookId) {
        const book = books.find(b => b.id === bookId);
        if (!book) return;

        // Calculate queue position
        const currentQueueSize = waitlists.filter(w => w.bookId === bookId).length;
        const position = currentQueueSize + 1;

        const newWaitlist = {
            id: waitlists.length > 0 ? Math.max(...waitlists.map(w => w.id)) + 1 : 1,
            userId: currentUser.id,
            bookId: book.id,
            queuePosition: position,
            joinedAt: new Date().toISOString()
        };

        waitlists.push(newWaitlist);
        setStore("lc_waitlists", waitlists);

        addAuditLog("WAITLIST_JOINED", `Student @${currentUser.username} joined waitlist queue for '${book.title}' at position ${position}.`, currentUser.id);
        showToast("Waitlist Joined", `You are at position #${position} for '${book.title}'.`, "success");

        renderViewData(currentActiveTab);
    }

    // Cancel Waitlist Hold
    function cancelWaitlist(waitId) {
        const hold = waitlists.find(w => w.id === waitId);
        if (!hold) return;

        const book = books.find(b => b.id === hold.bookId);

        // Remove
        waitlists = waitlists.filter(w => w.id !== waitId);
        
        // Re-calculate queue positions for other users on same book
        let position = 1;
        waitlists.filter(w => w.bookId === hold.bookId)
            .sort((a,b) => new Date(a.joinedAt) - new Date(b.joinedAt))
            .forEach(item => {
                item.queuePosition = position++;
            });

        setStore("lc_waitlists", waitlists);
        addAuditLog("WAITLIST_CANCELLED", `Student @${currentUser.username} cancelled waitlist hold for '${book ? book.title : hold.bookId}'.`, currentUser.id);
        showToast("Hold Cancelled", "Book reservation hold cancelled successfully.", "info");

        renderViewData(currentActiveTab);
    }

    // Settle All Student Fines
    function settleAllStudentFines() {
        const myTxs = transactions.filter(t => t.userId === currentUser.id);
        const myTxIds = myTxs.map(t => t.id);
        
        let paymentAmt = 0.00;
        let count = 0;

        fines.forEach(f => {
            if (myTxIds.includes(f.transactionId) && f.paymentStatus !== "PAID") {
                paymentAmt += (f.fineAmount - f.paidAmount);
                f.paidAmount = f.fineAmount;
                f.paymentStatus = "PAID";
                f.paidAt = new Date().toISOString();
                count++;
            }
        });

        if (count > 0) {
            setStore("lc_fines", fines);
            addAuditLog("FINE_PAYMENT", `Settled ${count} outstanding fine invoice(s) totaling $${paymentAmt.toFixed(2)}.`, currentUser.id);
            showToast("Payment Successful", `Cleared $${paymentAmt.toFixed(2)} fine balance successfully!`, "success");
            
            // Close Payment Modal
            closeModal(elements.paymentModal);
            renderViewData(currentActiveTab);
        }
    }

    // Register User (Librarian Screen)
    function registerNewUser(fullName, username, email, password, role) {
        // Validate uniqueness
        const userExists = users.some(u => u.username.toLowerCase() === username.toLowerCase() || u.email.toLowerCase() === email.toLowerCase());
        
        if (userExists) {
            showToast("Registration Error", "Username or email is already registered.", "danger");
            return;
        }

        const newUser = {
            id: users.length > 0 ? Math.max(...users.map(u => u.id)) + 1 : 1,
            fullName: fullName,
            username: username,
            passwordHash: password, // For simulation
            email: email,
            role: role,
            status: "ACTIVE"
        };

        users.push(newUser);
        setStore("lc_users", users);

        addAuditLog("USER_REGISTERED", `Registered new account: ${username} (${role}).`);
        showToast("Success", `User ${fullName} registered successfully.`, "success");

        renderViewData(currentActiveTab);
    }

    // Save Book (Add / Edit)
    function saveBook(id, title, author, isbn, categoryId, totalCopies, availableCopies) {
        categoryId = parseInt(categoryId);
        totalCopies = parseInt(totalCopies);
        availableCopies = parseInt(availableCopies);

        // Validation
        if (availableCopies > totalCopies) {
            showToast("Validation Error", "Available copies cannot exceed total copies.", "danger");
            return;
        }

        if (id) {
            // Edit existing
            const book = books.find(b => b.id === parseInt(id));
            if (!book) return;

            book.title = title;
            book.author = author;
            book.isbn = isbn;
            book.categoryId = categoryId;
            book.totalCopies = totalCopies;
            book.availableCopies = availableCopies;

            setStore("lc_books", books);
            addAuditLog("BOOK_UPDATED", `Updated details for book '${title}' (ISBN: ${isbn}).`);
            showToast("Book Updated", `Successfully saved changes for '${title}'.`, "success");
        } else {
            // Create new
            // Check uniqueness of ISBN
            if (books.some(b => b.isbn === isbn)) {
                showToast("Error", "A book with this ISBN already exists.", "danger");
                return;
            }

            const newBook = {
                id: books.length > 0 ? Math.max(...books.map(b => b.id)) + 1 : 1,
                title: title,
                isbn: isbn,
                author: author,
                categoryId: categoryId,
                totalCopies: totalCopies,
                availableCopies: availableCopies
            };

            books.push(newBook);
            setStore("lc_books", books);

            addAuditLog("BOOK_ADDED", `Added new book: '${title}' (ISBN: ${isbn}) to catalog.`);
            showToast("Success", `Added '${title}' to inventory.`, "success");
        }

        closeModal(elements.bookModal);
        renderViewData(currentActiveTab);
    }

    // ==========================================
    // 9. MODAL CONTROLLERS
    // ==========================================

    function openModal(modal) {
        elements.modalOverlay.classList.add("active");
        modal.classList.add("active");
    }

    function closeModal(modal) {
        elements.modalOverlay.classList.remove("active");
        modal.classList.remove("active");
    }

    function openEditBookModal(book) {
        elements.bookModalTitle.textContent = "Modify Book Details";
        document.getElementById("book-id").value = book.id;
        document.getElementById("book-title").value = book.title;
        document.getElementById("book-author").value = book.author;
        document.getElementById("book-isbn").value = book.isbn;
        document.getElementById("book-category").value = book.categoryId;
        document.getElementById("book-total-copies").value = book.totalCopies;
        document.getElementById("book-available-copies").value = book.availableCopies;
        
        openModal(elements.bookModal);
    }

    function openAddBookModal() {
        elements.bookModalTitle.textContent = "Add New Book Catalog";
        document.getElementById("book-id").value = "";
        elements.bookForm.reset();
        
        openModal(elements.bookModal);
    }

    function openPaymentModal(dueAmount) {
        elements.paymentDueDisplay.textContent = `$${dueAmount.toFixed(2)}`;
        elements.paymentForm.reset();
        openModal(elements.paymentModal);
    }

    // ==========================================
    // 10. AUTHENTICATION & LOGIN PROCESS
    // ==========================================

    function login(username, password, role) {
        const user = users.find(u => u.username.toLowerCase() === username.toLowerCase().trim() && u.passwordHash === password);
        
        if (!user) {
            showToast("Access Denied", "Invalid username or password credentials.", "danger");
            return;
        }

        if (user.role !== role) {
            showToast("Access Denied", `You do not have the credentials for the ${role} portal.`, "danger");
            return;
        }

        if (user.status === "SUSPENDED") {
            showToast("Access Suspended", "Your account has been suspended. Please contact a librarian.", "danger");
            return;
        }

        // Login success
        currentUser = user;
        showToast("Session Established", `Welcome back, ${user.fullName}!`, "success");
        addAuditLog("USER_LOGIN", `Authenticated user session for @${user.username} (${user.role}).`);

        // Update Shell Details
        elements.shellUserRole.textContent = user.role;
        elements.shellUserFullname.textContent = user.fullName;
        elements.shellUserEmail.textContent = user.email;
        elements.shellAvatar.textContent = getInitials(user.fullName);

        // Transition Screen
        elements.loginScreen.classList.remove("active");
        elements.mainShell.classList.add("active");

        // Build Nav
        renderSidebar();
        populateCategoryDropdowns();

        // Navigate to default tab
        const defaultTab = NAV_ITEMS[user.role][0].id;
        switchTab(defaultTab);
    }

    function logout() {
        if (currentUser) {
            addAuditLog("USER_LOGOUT", `Closed authenticated session for @${currentUser.username}.`);
            showToast("Session Terminated", `Goodbye, ${currentUser.fullName}.`, "info");
        }
        currentUser = null;
        elements.mainShell.classList.remove("active");
        elements.loginScreen.classList.add("active");
        elements.loginForm.reset();
    }

    // ==========================================
    // 11. EVENT LISTENERS
    // ==========================================

    // Login Form Submit
    elements.loginForm.addEventListener("submit", (e) => {
        e.preventDefault();
        const username = elements.loginUsername.value;
        const password = elements.loginPassword.value;
        const role = elements.loginRole.value;
        login(username, password, role);
    });

    // Quick Access Button Clicks
    document.querySelectorAll(".quick-cred-btn").forEach(btn => {
        btn.addEventListener("click", () => {
            elements.loginUsername.value = btn.dataset.user;
            elements.loginPassword.value = btn.dataset.pass;
            elements.loginRole.value = btn.dataset.role;
            
            showToast("Demo Autofill", `Autofilled credentials for @${btn.dataset.user}.`, "info");
        });
    });

    // Logout click
    elements.logoutBtn.addEventListener("click", logout);

    // Book search filters
    elements.libBookSearch.addEventListener("input", renderBooksTable);
    elements.libBookFilterCategory.addEventListener("change", renderBooksTable);
    elements.studentBookSearch.addEventListener("input", renderStudentCatalog);
    elements.studentBookFilterCategory.addEventListener("change", renderStudentCatalog);

    // Open Book Modal
    elements.openAddBookModalBtn.addEventListener("click", openAddBookModal);

    // Close Book Modals
    elements.closeBookModal.addEventListener("click", () => closeModal(elements.bookModal));
    elements.cancelBookModal.addEventListener("click", () => closeModal(elements.bookModal));
    
    // Close Payment Modals
    elements.closePaymentModal.addEventListener("click", () => closeModal(elements.paymentModal));
    elements.cancelPaymentModal.addEventListener("click", () => closeModal(elements.paymentModal));

    // Save Book Form Submit
    elements.bookForm.addEventListener("submit", (e) => {
        e.preventDefault();
        const id = document.getElementById("book-id").value;
        const title = document.getElementById("book-title").value;
        const author = document.getElementById("book-author").value;
        const isbn = document.getElementById("book-isbn").value;
        const categoryId = document.getElementById("book-category").value;
        const totalCopies = document.getElementById("book-total-copies").value;
        const availableCopies = document.getElementById("book-available-copies").value;
        
        saveBook(id, title, author, isbn, categoryId, totalCopies, availableCopies);
    });

    // Register User Form Submit
    elements.registerUserForm.addEventListener("submit", (e) => {
        e.preventDefault();
        const fullName = document.getElementById("reg-fullname").value;
        const username = document.getElementById("reg-username").value;
        const email = document.getElementById("reg-email").value;
        const password = document.getElementById("reg-password").value;
        const role = document.getElementById("reg-role").value;

        registerNewUser(fullName, username, email, password, role);
        elements.registerUserForm.reset();
    });

    // Issue Book Form Submit
    elements.issueBookForm.addEventListener("submit", (e) => {
        e.preventDefault();
        const userId = elements.issueUserId.value;
        const bookId = elements.issueBookId.value;
        const days = document.getElementById("issue-days").value;

        issueBook(userId, bookId, days);
        elements.issueBookForm.reset();
    });

    // Student Pay Fines Banner Button
    elements.studentPayFinesBtn.addEventListener("click", () => {
        // Calculate outstanding fine sum
        const myTxs = transactions.filter(t => t.userId === currentUser.id);
        const myTxIds = myTxs.map(t => t.id);
        const outstandingSum = fines
            .filter(f => myTxIds.includes(f.transactionId) && f.paymentStatus !== "PAID")
            .reduce((sum, f) => sum + (f.fineAmount - f.paidAmount), 0);

        if (outstandingSum > 0) {
            openPaymentModal(outstandingSum);
        }
    });

    // Settle Payment Form Submit
    elements.paymentForm.addEventListener("submit", (e) => {
        e.preventDefault();
        settleAllStudentFines();
    });

    // Clear Audit Logs (Librarian Button)
    elements.clearAuditLogsBtn.addEventListener("click", () => {
        if (confirm("Are you sure you want to clear the security audit logs? This action is recorded in a new log file.")) {
            auditLogs = [];
            setStore("lc_audit_logs", auditLogs);
            addAuditLog("AUDIT_LOGS_CLEARED", "System audit trails manually truncated by Administrator.");
            renderAuditLogs();
            showToast("Logs Cleared", "Audit log files truncated.", "success");
        }
    });

    // Navigate to transaction list from dashboard shortcut button
    const btnNavTxs = document.querySelector(".btn-navigate-txs");
    if (btnNavTxs) {
        btnNavTxs.addEventListener("click", () => {
            switchTab("lib-transactions");
        });
    }

    // Modal overlay click closes modals
    elements.modalOverlay.addEventListener("click", () => {
        closeModal(elements.bookModal);
        closeModal(elements.paymentModal);
    });

    // Init display
    lucide.createIcons();
});
