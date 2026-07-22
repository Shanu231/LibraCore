# LibraCore Database Design & Configuration

This document specifies the database normalization, table mappings, validation constraints, index strategies, transaction isolation parameters, and connection pooling tunings used in LibraCore Enterprise.

---

## 1. Database Schema Design (3NF Normalization)

The database schema is designed in **Third Normal Form (3NF)** to eliminate redundancy and maintain operational integrity.

* **First Normal Form (1NF)**: Every table cell contains single atomic values; duplicate columns are forbidden.
* **Second Normal Form (2NF)**: All non-key attributes rely entirely on the primary key, avoiding partial dependencies.
* **Third Normal Form (3NF)**: Transitive functional dependencies are eliminated (non-key columns depend only on primary keys). For example, `fine_payments` links directly to a unique `borrow_transaction` ID rather than redundantly tracking the borrower’s username or email.

---

## 2. Table Specifications

Detailed structure of the tables:

### `categories`
Tracks catalog groupings.
* `id` (INT, PK, AUTO_INCREMENT)
* `name` (VARCHAR(100), UNIQUE, NOT NULL): Indexed for rapid categorization scans.
* `description` (TEXT): Optional category descriptions.

### `books`
Tracks book records and real-time inventory counts.
* `id` (BIGINT, PK, AUTO_INCREMENT)
* `title` (VARCHAR(255), NOT NULL)
* `isbn` (VARCHAR(13), UNIQUE, NOT NULL): Searched heavily; indexed as a unique constraint.
* `author` (VARCHAR(255), NOT NULL): Indexed for catalog search filtering.
* `category_id` (INT, FK, NOT NULL): Links to `categories.id`.
* `total_copies` (INT, NOT NULL, DEFAULT 1)
* `available_copies` (INT, NOT NULL): Enforced via check constraint: `0 <= available_copies <= total_copies`.

### `users`
Tracks system users and authentication credentials.
* `id` (BIGINT, PK, AUTO_INCREMENT)
* `username` (VARCHAR(50), UNIQUE, NOT NULL)
* `password_hash` (VARCHAR(255), NOT NULL): Salted BCrypt password hash.
* `email` (VARCHAR(100), UNIQUE, NOT NULL)
* `role` (ENUM('ADMIN', 'LIBRARIAN', 'STUDENT'), NOT NULL)
* `status` (ENUM('ACTIVE', 'SUSPENDED'), NOT NULL, DEFAULT 'ACTIVE')
* `created_at` (TIMESTAMP, DEFAULT CURRENT_TIMESTAMP)

### `borrow_transactions`
Tracks checkout lifecycles and renewals.
* `id` (BIGINT, PK, AUTO_INCREMENT)
* `user_id` (BIGINT, FK, NOT NULL): Foreign key referencing `users.id`.
* `book_id` (BIGINT, FK, NOT NULL): Foreign key referencing `books.id`.
* `borrow_date` (DATE, NOT NULL)
* `due_date` (DATE, NOT NULL)
* `return_date` (DATE, NULL): Populated upon check-in.
* `status` (ENUM('ISSUED', 'RETURNED', 'OVERDUE'), NOT NULL, DEFAULT 'ISSUED')
* `renewal_count` (INT, NOT NULL, DEFAULT 0): Enforced via check limit `<= 3`.

### `reservations`
Tracks book hold requests.
* `id` (BIGINT, PK, AUTO_INCREMENT)
* `user_id` (BIGINT, FK, NOT NULL)
* `book_id` (BIGINT, FK, NOT NULL)
* `reservation_date` (TIMESTAMP, DEFAULT CURRENT_TIMESTAMP)
* `expiry_date` (TIMESTAMP, NOT NULL): Holds expire automatically after 3 days if not fulfilled.
* `status` (ENUM('PENDING', 'FULFILLED', 'EXPIRED', 'CANCELLED'), NOT NULL, DEFAULT 'PENDING')

### `waitlist`
Tracks waiting queue order when books are out of stock.
* `id` (BIGINT, PK, AUTO_INCREMENT)
* `user_id` (BIGINT, FK, NOT NULL)
* `book_id` (BIGINT, FK, NOT NULL)
* `queue_position` (INT, NOT NULL)
* `joined_at` (TIMESTAMP, DEFAULT CURRENT_TIMESTAMP)
* *Constraint*: `UNIQUE(book_id, user_id)`: A user can join a book's waitlist only once.

### `fine_payments`
Tracks fines generated from overdue returns.
* `id` (BIGINT, PK, AUTO_INCREMENT)
* `transaction_id` (BIGINT, FK, NOT NULL): Foreign key referencing `borrow_transactions.id`.
* `fine_amount` (DECIMAL(10,2), NOT NULL)
* `paid_amount` (DECIMAL(10,2), NOT NULL, DEFAULT 0.00)
* `payment_status` (ENUM('UNPAID', 'PARTIALLY_PAID', 'PAID'), NOT NULL, DEFAULT 'UNPAID')
* `paid_at` (TIMESTAMP, NULL)

### `audit_logs`
Tracks security and operations actions.
* `id` (BIGINT, PK, AUTO_INCREMENT)
* `user_id` (BIGINT, FK, NULL): Referencing user; NULL indicates system action.
* `action` (VARCHAR(100), NOT NULL)
* `details` (TEXT)
* `created_at` (TIMESTAMP, DEFAULT CURRENT_TIMESTAMP)

---

## 3. Database Indexing Strategy

To guarantee rapid catalog searches and sub-millisecond query responses under high volumes, index mappings are defined on search-heavy columns:

1. **Primary/Unique Keys**: Primary keys (`id`) and Unique constraints (`isbn`, `username`, `email`, `categories.name`) are automatically indexed by MySQL via B-Tree index mappings.
2. **Foreign Key Indexes**: Every foreign key column (`book_id`, `user_id`, `category_id`, `transaction_id`) is explicitly indexed to speed up relational join operations.
3. **Search Optimization Indexes**:
   - `idx_books_author`: B-Tree index on `books(author)` to optimize searches by author.
   - `idx_books_title`: B-Tree index on `books(title)` to speed up prefix searches on title.
   - `idx_borrow_status`: B-Tree index on `borrow_transactions(status)` to optimize overdue check sweeps.

---

## 4. Transaction Management & Concurrency Controls

### Isolation Levels
By default, LibraCore transaction contexts run under the database's default **`REPEATABLE READ`** isolation level:
* **Dirty Reads Prevention**: Threads cannot see uncommitted modifications from other transactions.
* **Non-Repeatable Reads Prevention**: Ensures that reading the same row multiple times during a single transaction yields identical values.
* **Phantom Reads Protection**: Leveraged via next-key locking mechanisms inside InnoDB.

### Double-Booking Prevention Strategy
To prevent race conditions when two users attempt to borrow the last available copy of a book concurrently:
- We execute inventory checks inside the transaction context.
- We utilize database constraints (`CHECK (available_copies >= 0)`) as a safety net. If a race condition attempts to reduce `available_copies` below zero, the MySQL engine rejects the update and throws an exception, causing the `TransactionManager` to trigger an automatic rollback.

---

## 5. Connection Pool Strategy (HikariCP)

HikariCP is selected as the enterprise connection pooling provider. It is tuned for fast connection handoffs and low thread contentions:

* **`maximumPoolSize` (10)**: Sets the maximum number of active database connections, preventing thread exhaustion on the MySQL engine.
* **`minimumIdle` (2)**: Retains at least two idle connection contexts warm to eliminate startup latency when a user initiates a request.
* **`connectionTimeout` (30000 ms)**: Prevents client threads from blocking indefinitely when the pool is full; throws an exception after 30 seconds.
* **`idleTimeout` (600000 ms)**: Releases idle connections exceeding the minimum count after 10 minutes.
* **`maxLifetime` (1800000 ms)**: Recreates connections after 30 minutes to clean up stale socket leaks.
* **`leakDetectionThreshold` (2000 ms)**: Logs a warning stack trace if a database connection is checked out of the pool for more than 2 seconds, helping identify unclosed database connection bugs.
