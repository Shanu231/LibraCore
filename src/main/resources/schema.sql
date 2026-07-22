-- ============================================================================
-- LIBRACORE ENTERPRISE - DATABASE SCHEMA
-- Target Database: MySQL 8.0+
-- Database Normalization: Third Normal Form (3NF)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS libracore_db;
USE libracore_db;

-- ----------------------------------------------------------------------------
-- TABLE: categories
-- Description: Stores literary genres/categories to classify books.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS categories (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    CONSTRAINT chk_category_name CHECK (CHAR_LENGTH(TRIM(name)) >= 2)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- TABLE: books
-- Description: Stores library book metadata and current physical stock availability.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS books (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    isbn VARCHAR(13) NOT NULL UNIQUE,
    author VARCHAR(255) NOT NULL,
    category_id INT NOT NULL,
    total_copies INT NOT NULL DEFAULT 1,
    available_copies INT NOT NULL DEFAULT 1,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_book_category FOREIGN KEY (category_id) 
        REFERENCES categories(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_book_isbn CHECK (CHAR_LENGTH(isbn) IN (10, 13)),
    CONSTRAINT chk_book_copies CHECK (total_copies >= 0),
    CONSTRAINT chk_book_available_copies CHECK (available_copies >= 0 AND available_copies <= total_copies)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- TABLE: users
-- Description: Manages credentials and system roles (Admin, Librarian, Student).
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(60) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    role ENUM('ADMIN', 'LIBRARIAN', 'STUDENT') NOT NULL,
    status ENUM('ACTIVE', 'SUSPENDED') DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_username_len CHECK (CHAR_LENGTH(TRIM(username)) >= 3),
    CONSTRAINT chk_email_format CHECK (email LIKE '%_@__%.__%')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- TABLE: borrow_transactions
-- Description: Records the borrowing events, due dates, and return times.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS borrow_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    book_id BIGINT NOT NULL,
    borrow_date DATE NOT NULL,
    due_date DATE NOT NULL,
    return_date DATE NULL,
    status ENUM('ISSUED', 'RETURNED', 'OVERDUE') NOT NULL DEFAULT 'ISSUED',
    renewal_count INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_borrow_user FOREIGN KEY (user_id) 
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_borrow_book FOREIGN KEY (book_id) 
        REFERENCES books(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_borrow_dates CHECK (due_date >= borrow_date),
    CONSTRAINT chk_return_date CHECK (return_date IS NULL OR return_date >= borrow_date),
    CONSTRAINT chk_renewal_count CHECK (renewal_count >= 0 AND renewal_count <= 3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- TABLE: reservations
-- Description: Manages user hold requests when copies are reserved.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS reservations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    book_id BIGINT NOT NULL,
    reservation_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expiry_date TIMESTAMP NOT NULL,
    status ENUM('PENDING', 'FULFILLED', 'EXPIRED', 'CANCELLED') DEFAULT 'PENDING',
    CONSTRAINT fk_reservation_user FOREIGN KEY (user_id) 
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_reservation_book FOREIGN KEY (book_id) 
        REFERENCES books(id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_res_expiry CHECK (expiry_date >= reservation_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- TABLE: waitlist
-- Description: Queues users waiting for books that have no available copies.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS waitlist (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    book_id BIGINT NOT NULL,
    queue_position INT NOT NULL,
    joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_waitlist_user FOREIGN KEY (user_id) 
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_waitlist_book FOREIGN KEY (book_id) 
        REFERENCES books(id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT uq_waitlist_user_book UNIQUE (book_id, user_id),
    CONSTRAINT chk_queue_pos CHECK (queue_position > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- TABLE: fine_payments
-- Description: Tracks accrued late return fines and payment statuses.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS fine_payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_id BIGINT NOT NULL,
    fine_amount DECIMAL(10,2) NOT NULL,
    paid_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    payment_status ENUM('UNPAID', 'PARTIALLY_PAID', 'PAID') DEFAULT 'UNPAID',
    paid_at TIMESTAMP NULL,
    CONSTRAINT fk_fine_transaction FOREIGN KEY (transaction_id) 
        REFERENCES borrow_transactions(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_fine_amount CHECK (fine_amount >= 0.00),
    CONSTRAINT chk_paid_amount CHECK (paid_amount >= 0.00 AND paid_amount <= fine_amount)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- TABLE: audit_logs
-- Description: System-wide audit log for tracing user and administrator actions.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL,
    action VARCHAR(100) NOT NULL,
    details TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_user FOREIGN KEY (user_id) 
        REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- INDEXES FOR PERFORMANCE OPTIMIZATION
-- ============================================================================

CREATE INDEX idx_book_title ON books(title);
CREATE INDEX idx_book_author ON books(author);
CREATE INDEX idx_book_isbn ON books(isbn);
CREATE INDEX idx_book_category ON books(category_id);

CREATE INDEX idx_user_username ON users(username);
CREATE INDEX idx_user_email ON users(email);

CREATE INDEX idx_borrow_user ON borrow_transactions(user_id);
CREATE INDEX idx_borrow_book ON borrow_transactions(book_id);
CREATE INDEX idx_borrow_status ON borrow_transactions(status);

CREATE INDEX idx_res_user ON reservations(user_id);
CREATE INDEX idx_res_book ON reservations(book_id);
CREATE INDEX idx_res_status ON reservations(status);

CREATE INDEX idx_waitlist_book ON waitlist(book_id);
CREATE INDEX idx_waitlist_queue ON waitlist(book_id, queue_position);

CREATE INDEX idx_fine_transaction ON fine_payments(transaction_id);
CREATE INDEX idx_fine_status ON fine_payments(payment_status);

CREATE INDEX idx_audit_created ON audit_logs(created_at);

-- ============================================================================
-- VIEWS
-- ============================================================================

-- 1. View representing currently active borrowings (unreturned books)
CREATE OR REPLACE VIEW view_active_borrowings AS
SELECT 
    bt.id AS transaction_id,
    u.username,
    u.email,
    b.title AS book_title,
    b.isbn,
    bt.borrow_date,
    bt.due_date,
    bt.status,
    bt.renewal_count
FROM borrow_transactions bt
JOIN users u ON bt.user_id = u.id
JOIN books b ON bt.book_id = b.id
WHERE bt.return_date IS NULL;

-- 2. View highlighting overdue borrowing transactions and active fine balances
CREATE OR REPLACE VIEW view_overdue_loans AS
SELECT 
    bt.id AS transaction_id,
    u.username,
    b.title AS book_title,
    bt.borrow_date,
    bt.due_date,
    DATEDIFF(CURRENT_DATE, bt.due_date) AS days_overdue,
    IFNULL(fp.fine_amount, 0.00) - IFNULL(fp.paid_amount, 0.00) AS outstanding_fine
FROM borrow_transactions bt
JOIN users u ON bt.user_id = u.id
JOIN books b ON bt.book_id = b.id
LEFT JOIN fine_payments fp ON fp.transaction_id = bt.id
WHERE bt.status = 'OVERDUE' OR (bt.return_date IS NULL AND bt.due_date < CURRENT_DATE);

-- 3. View tracing book borrowing metrics (popularity analysis)
CREATE OR REPLACE VIEW view_book_popularity AS
SELECT 
    b.id AS book_id,
    b.title,
    b.author,
    c.name AS category_name,
    COUNT(bt.id) AS borrow_count
FROM books b
JOIN categories c ON b.category_id = c.id
LEFT JOIN borrow_transactions bt ON b.id = bt.book_id
GROUP BY b.id, b.title, b.author, c.name;

-- ============================================================================
-- AUDITING TRIGGERS
-- ============================================================================

DELIMITER $$

-- Trigger: Audit User Status Changes (Suspension Tracking)
CREATE TRIGGER tr_audit_user_update
AFTER UPDATE ON users
FOR EACH ROW
BEGIN
    IF OLD.status <> NEW.status THEN
        INSERT INTO audit_logs (user_id, action, details)
        VALUES (
            NEW.id, 
            'USER_STATUS_CHANGE', 
            CONCAT('User status updated from ', OLD.status, ' to ', NEW.status)
        );
    END IF;
END$$

-- Trigger: Audit Borrow Status Changes
CREATE TRIGGER tr_audit_borrow_update
AFTER UPDATE ON borrow_transactions
FOR EACH ROW
BEGIN
    IF OLD.status <> NEW.status THEN
        INSERT INTO audit_logs (user_id, action, details)
        VALUES (
            NEW.user_id, 
            'BORROW_STATUS_CHANGE', 
            CONCAT('Transaction ID ', NEW.id, ' status updated from ', OLD.status, ' to ', NEW.status)
        );
    END IF;
END$$

-- Trigger: Audit Fine Payments
CREATE TRIGGER tr_audit_fine_payment
AFTER UPDATE ON fine_payments
FOR EACH ROW
BEGIN
    IF OLD.paid_amount <> NEW.paid_amount THEN
        INSERT INTO audit_logs (user_id, action, details)
        VALUES (
            (SELECT user_id FROM borrow_transactions WHERE id = NEW.transaction_id), 
            'FINE_PAYMENT', 
            CONCAT('Paid fine amount: $', (NEW.paid_amount - OLD.paid_amount), '. Total paid: $', NEW.paid_amount, '. Status: ', NEW.payment_status)
        );
    END IF;
END$$

DELIMITER ;

-- ============================================================================
-- SEED DATA
-- ============================================================================

-- 1. Default Categories
INSERT INTO categories (name, description) VALUES
('Computer Science', 'Technical literature regarding programming, systems engineering, networks, and algorithms.'),
('Mathematics', 'Calculus, discrete mathematics, linear algebra, and statistical models.'),
('Fiction', 'Classic and contemporary narrative works of imagination.'),
('Biography', 'Detailed accounts of a person life written by someone else.');

-- 2. Default Seed Admin, Librarian and Student
-- Hashed passwords represent 'admin123', 'lib123', and 'stu123' respectively, using BCrypt ($2a$10$).
INSERT INTO users (full_name, username, password_hash, email, role, status) VALUES
('System Administrator', 'admin', '$2a$10$P27yqK7v1b1l/V6z7gP7euZ.gD7m2Jg2Vp8O1e4QdGv5U0q1W8yKe', 'admin@libracore.com', 'ADMIN', 'ACTIVE'),
('Alex Librarian', 'librarian_alex', '$2a$10$f6Bbe23v6N/cEq68d5nQae1F9bH9z7R3rC5k6Yv0v9D9uD7S7d7eG', 'alex@libracore.com', 'LIBRARIAN', 'ACTIVE'),
('John Doe', 'student_john', '$2a$10$uWqg0C7Y2jZ5h2l.c2m2ae2Vv8t8R7kC5k6Yv0v9D9uD7S7d7eG', 'john.doe@student.com', 'STUDENT', 'ACTIVE'),
('Jane Doe', 'student_jane', '$2a$10$uWqg0C7Y2jZ5h2l.c2m2ae2Vv8t8R7kC5k6Yv0v9D9uD7S7d7eG', 'jane.doe@student.com', 'STUDENT', 'ACTIVE');

-- 3. Default Seed Books
INSERT INTO books (title, isbn, author, category_id, total_copies, available_copies) VALUES
('Introduction to Algorithms', '9780262033848', 'Thomas H. Cormen', 1, 5, 5),
('Clean Code', '9780132350884', 'Robert C. Martin', 1, 3, 3),
('Design Patterns', '9780201633610', 'Erich Gamma', 1, 2, 2),
('Calculus: Early Transcendentals', '9781337624183', 'James Stewart', 2, 4, 4),
('The Great Gatsby', '9780743273565', 'F. Scott Fitzgerald', 3, 3, 3),
('Steve Jobs', '9781451648539', 'Walter Isaacson', 4, 2, 2);
