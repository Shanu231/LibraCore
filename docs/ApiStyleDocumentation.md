# LibraCore API Style Documentation

This document describes the core business operations of LibraCore Enterprise as if they were RESTful API contracts. This specification outlines inputs, outputs, validation constraints, business validation rules, and exceptions.

---

## 1. Authentication API (`/auth/login`)

Authenticates system users and initializes an active session.

### Request Payload
* **`username`** (String, Required): Plaintext username. Must be non-empty and between 3 and 50 characters.
* **`password`** (String, Required): Plaintext password.

### Response Payload
* **`sessionId`** (UUID/String): Active session token.
* **`user`**: User profile details:
  * `id` (Long)
  * `username` (String)
  * `email` (String)
  * `role` (String: ADMIN, LIBRARIAN, STUDENT)
  * `status` (String: ACTIVE, SUSPENDED)
* **`expiresAt`** (ISO-8601 Timestamp): In-memory session expiration deadline.

### Exceptions
* `AuthenticationException` (401 Unauthorized):
  * Cause: Username or password does not match.
  * Cause: User account status is currently `SUSPENDED`.
  * Cause: Account is temporarily locked due to multiple failed login attempts.

### Business Rules
1. **Lockout Policy**: After **5 consecutive login failures**, the username is locked out. Subsequent login attempts throw an `AuthenticationException` immediately without querying the database.

---

## 2. Circulation API (`/circulation/borrow`)

Issues a library book copy to a student.

### Request Parameters
* **`userId`** (Long, Required): ID of the borrowing student.
* **`bookId`** (Long, Required): ID of the target book.

### Response Payload
* **`transactionId`** (Long): ID of the newly generated transaction.
* **`borrowDate`** (ISO Date): Date of issue.
* **`dueDate`** (ISO Date): Target return deadline (calculated dynamically as `borrowDate + 14 days`).
* **`status`** (String: ISSUED)

### Exceptions
* `EntityNotFoundException` (404 Not Found): User ID or Book ID does not exist in the database.
* `BusinessRuleViolationException` (400 Bad Request):
  * Cause: User status is currently `SUSPENDED`.
  * Cause: User has outstanding unpaid fine balances.
  * Cause: User has reached their maximum borrowing limit of **5 active loans**.
* `BookUnavailableException` (409 Conflict): Book has 0 copies currently available.

### Business Rules
1. **Inventory Control**: Successful borrows decrement `available_copies` of the target book by 1.
2. **Transaction boundary**: The operation is executed inside an atomic transaction block. If fine validations fail, the transaction is rolled back.

---

## 3. Return Circulation API (`/circulation/return`)

Processes a returned book copy and resolves outstanding balances.

### Request Parameters
* **`transactionId`** (Long, Required): The active borrowing transaction ID.

### Response Payload
* **`transactionId`** (Long)
* **`returnDate`** (ISO Date): Date returned.
* **`status`** (String: RETURNED)
* **`fineAccrued`** (Decimal): Penalty amount accrued if checked-in past the due date.
* **`fineId`** (Long, Nullable): Associated fine record ID if a penalty was generated.

### Exceptions
* `EntityNotFoundException` (404 Not Found): Transaction ID does not exist.
* `BusinessRuleViolationException` (400 Bad Request): Transaction is already marked as `RETURNED`.

### Business Rules
1. **Inventory Reclaim**: Reclaims the copy by incrementing the book's `available_copies` by 1.
2. **Fine Calculation**: Checks if `returnDate` is past `dueDate`. If late, it generates a `FinePayment` calculated at a rate of **$0.50 per late day**. The status of the fine is set to `UNPAID`.

---

## 4. Reservation API (`/circulation/reserve`)

Places a hold request on an available library book.

### Request Parameters
* **`userId`** (Long, Required): ID of the student.
* **`bookId`** (Long, Required): ID of the book.

### Response Payload
* **`reservationId`** (Long)
* **`status`** (String: PENDING)
* **`reservationDate`** (ISO-8601 Timestamp)
* **`expiryDate`** (ISO-8601 Timestamp): Hold deadline (calculated as `reservationDate + 3 days`).

### Exceptions
* `BusinessRuleViolationException` (400 Bad Request): User is currently `SUSPENDED`.
* `BookUnavailableException` (409 Conflict): There are no available copies of this book to reserve.

### Business Rules
1. **Hold Allocation**: Reserving a book decrements its `available_copies` by 1.
2. **Hold Expiry**: Expired holds (`status = EXPIRED`) are swept, updating the book's `available_copies` back up by 1.

---

## 5. Catalog Search API (`/catalog/search`)

Searches the library catalog for books matching filter criteria.

### Request Parameters
* **`query`** (String, Optional): Search keywords.
* **`category`** (String, Optional): Category name filter.
* **`limit`** (Integer, Optional): Pagination page size (defaults to 10).
* **`offset`** (Integer, Optional): Pagination offset page index (defaults to 0).

### Response Payload
* **`books`** (List): Matched book entities.
* **`totalRecords`** (Integer): Total matching records in the database.

### Business Rules
1. **Access Control**: Publicly accessible; does not require active session authorizations.
