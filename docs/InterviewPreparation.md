# LibraCore Technical Interview Preparation Guide (50 Q&As)

This document contains 50 advanced technical interview questions and detailed model answers based on the architecture, technologies, and patterns implemented in LibraCore Enterprise.

---

## Part 1: Core Java & Java 25

### Q1: Why did you choose Java 25 for LibraCore?
**Answer**: Java 25 is a Long-Term Support (LTS) release that introduces key performance and language features. We leverage Virtual Threads compatibility, Pattern Matching for `switch` blocks, record templates, and Sequenced Collections (like `LinkedHashMap.firstEntry()`), which simplify collections management and prepare the application for highly concurrent throughput.

### Q2: What is the benefit of virtual threads, and how would they impact LibraCore?
**Answer**: Traditional Java threads map 1:1 to OS kernel threads, which are expensive to create and switch. Virtual threads (JEP 444) run on top of carrier threads in a fork-join pool, allowing millions of concurrent tasks to execute. In LibraCore, virtual threads would allow us to handle thousands of concurrent CLI client sessions or report generation tasks without saturating the OS thread pool.

### Q3: Explain how the Builder Pattern is implemented in the model layer and why it is preferred.
**Answer**: We implement the Builder Pattern as static nested classes inside domain entities (e.g., `Book.Builder`). This is preferred over telescopes constructors because:
1. It prevents constructor pollution with multiple attributes.
2. It enforces immutability by keeping fields private and final on the enclosing class.
3. It centralizes validation during construction (the `.build()` method triggers a private `validate()` method).

### Q4: How does pattern matching in Java 25 improve code quality in your application?
**Answer**: Pattern matching for `switch` statements allows us to check both the type and the state of an object cleanly. For example, during UI routing, we can write:
```java
switch (currentUser.getRole()) {
    case STUDENT -> renderStudentMenu();
    case LIBRARIAN -> renderLibrarianMenu();
    case ADMIN -> renderAdminMenu();
}
```
This reduces typecasting code and improves compiler safety.

### Q5: How do you handle string concatenation in performance-critical sections (e.g., CSV compilation)?
**Answer**: In Java, using the `+` operator in a loop creates multiple temporary `StringBuilder` instances, wasting memory. We use `StringBuilder` initialized with a predicted buffer capacity to compile lines dynamically, ensuring $O(N)$ complexity and zero intermediate garbage collection overhead.

### Q6: Why did you make domain models (like `Book` or `User`) final?
**Answer**: Making domain models final prevents inheritance and class overrides. This maintains immutability, guarantees that business validations cannot be bypassed by subclasses, and allows the JIT compiler to optimize method calls via devirtualization.

### Q7: Explain Java's Classloader lifecycle and how it relates to singleton initialization in `ConnectionPool`.
**Answer**: Java loads and initializes classes lazily. We implement a thread-safe Singleton using class loader initialization (the holder pattern):
```java
private static class PoolHolder {
    private static final ConnectionPool INSTANCE = new ConnectionPool();
}
```
The JVM guarantees that `PoolHolder` is not loaded until `getInstance()` is called, and class loading is inherently synchronized, achieving thread safety without runtime synchronization overhead.

---

## Part 2: JDBC, HikariCP, & Database Infrastructure

### Q8: What is the difference between `Statement` and `PreparedStatement` in JDBC?
**Answer**: 
1. **PreparedStatement** pre-compiles the SQL query on the database server, allowing the database to reuse execution plans and improving performance.
2. **PreparedStatements** automatically escape parameter values, preventing SQL Injection attacks.
3. **Statement** parses SQL strings on every execution and is vulnerable to injection.

### Q9: How does connection pooling (HikariCP) improve application performance?
**Answer**: Establishing a physical TCP/IP socket connection to a database server is an expensive operation involving handshakes and authentication. HikariCP keeps a pool of active connection contexts warm. When the application requests a connection, it borrows a pre-established connection, reducing connection latency to sub-milliseconds.

### Q10: How do you configure HikariCP for connection leak detection?
**Answer**: We configure the `leakDetectionThreshold` parameter (e.g., set to 2000 ms). If a transaction checks out a database connection and does not close/return it to the pool within 2 seconds, HikariCP logs a warning stack trace showing where the connection was leaked, allowing developers to identify unclosed resources.

### Q11: What is the purpose of the `maxLifetime` configuration in HikariCP?
**Answer**: `maxLifetime` sets the maximum lifetime of a database connection in the pool. Recreating connections periodically (e.g., every 30 minutes) prevents connection errors caused by network timeouts, database resource limits, and minor socket memory leaks.

### Q12: Why do we write `setAutoCommit(false)` in transaction boundaries?
**Answer**: By default, JDBC connections operate in auto-commit mode (every statement runs as its own transaction). By setting `setAutoCommit(false)`, we instruct the database to buffer multiple statements. They will only commit to disk when we call `connection.commit()`, or roll back atomically on failure.

### Q13: How does Java's try-with-resources handle JDBC objects?
**Answer**: Java's try-with-resources statement requires that target resources implement the `java.lang.AutoCloseable` interface. On exiting the block, the compiler injects code to call `.close()` on statements, result sets, and connections automatically, preventing resource leakage.

### Q14: Explain the implementation and usage of `ThreadLocal` in your `TransactionManager`.
**Answer**: We store the active connection in a `private static final ThreadLocal<Connection> currentConnection = new ThreadLocal<>();` context. This binds the transaction connection to the current executing thread. Any child DAO called within this thread retrieves the connection via `TransactionManager.getConnection()`, ensuring atomic execution without passing JDBC objects as parameters.

---

## Part 3: MySQL & SQL Design

### Q15: What is Third Normal Form (3NF), and how is it achieved in LibraCore?
**Answer**: A database schema is in 3NF if it is in 2NF and has no transitive dependencies (columns must depend directly on the primary key, the whole key, and nothing but the key). In LibraCore, `fine_payments` links directly to a unique `transaction_id` instead of duplicating customer info, which would create operational update anomalies.

### Q16: Describe the indexes you created on the MySQL tables and your rationale.
**Answer**: We index columns heavily queried in `WHERE` clauses, `JOIN` conditions, and `ORDER BY` operations:
- Unique index on `books(isbn)` to accelerate catalog queries.
- B-Tree index on `books(author)` and `books(title)` to optimize search filters.
- Foreign key indexes (`category_id`, `user_id`, `book_id`) to speed up relational joins.

### Q17: What are the MySQL InnoDB transaction isolation levels, and which one does LibraCore use?
**Answer**: InnoDB provides four isolation levels:
1. `READ UNCOMMITTED`
2. `READ COMMITTED`
3. `REPEATABLE READ` (Default, used by LibraCore)
4. `SERIALIZABLE`
`REPEATABLE READ` prevents dirty reads and non-repeatable reads. It uses next-key locking to protect against phantom reads.

### Q18: What is a phantom read, and how does InnoDB prevent it under `REPEATABLE READ`?
**Answer**: A phantom read occurs when a transaction queries a range of rows, and a concurrent transaction inserts a new row matching the range, making it appear in subsequent queries. InnoDB prevents this under `REPEATABLE READ` using next-key locking, which locks index records and the gaps between them.

### Q19: Explain the difference between optimistic and pessimistic locking.
**Answer**:
- **Optimistic Locking**: Assumes conflicts are rare. It uses a version column on updates (`UPDATE table SET val = x, version = version + 1 WHERE id = y AND version = current_version`). If the row was modified concurrently, the update fails.
- **Pessimistic Locking**: Assumes conflicts are common. It locks rows immediately upon query (`SELECT ... FOR UPDATE`), blocking other transactions until the lock is released.

### Q20: How does LibraCore prevent double-booking of books when available copies are zero?
**Answer**: We enforce double-booking prevention at two levels:
1. **Business Layer**: Enforces checks (`book.getAvailableCopies() > 0`) before saving borrow transactions.
2. **Database Layer**: Enforces check constraints (`CHECK (available_copies >= 0)`) in the database engine. If concurrent borrows bypass service checks, the database rejects the second update, causing the transaction to roll back safely.

---

## Part 4: SOLID Principles & Design Patterns

### Q21: How does LibraCore respect the Single Responsibility Principle (SRP)?
**Answer**: Each class has a single, focused responsibility:
- `BookDAO` handles only SQL queries mapping for Book entities.
- `BookService` coordinates business logic and validations.
- `LibrarianMenu` manages only command line user interface interactions.

### Q22: Explain the Open/Closed Principle (OCP) using the search strategy in your codebase.
**Answer**: We implement OCP using polymorphism for book search filters. The service layer defines pluggable search strategies:
```java
public interface SearchStrategy {
    List<Book> search(String query);
}
```
We can add new search criteria (e.g., search by publication decade) by creating a new class implementing the interface, without modifying the existing service methods.

### Q23: How does your codebase respect the Liskov Substitution Principle (LSP)?
**Answer**: Interfaces define clear behavioral contracts. For example, any implementation of `GenericDAO` (such as `BookDAOImpl` or `UserDAOImpl`) can be substituted for the generic interface type without altering the correctness of the calling services.

### Q24: What is the Interface Segregation Principle (ISP), and how did you apply it?
**Answer**: ISP states that clients should not be forced to depend on interfaces they do not use. Instead of creating a monolithic DAO interface containing every query, we created separate interfaces (`BookDAO`, `UserDAO`, `AuditLogDAO`), keeping dependencies focused and clean.

### Q25: Explain Dependency Inversion (DIP) in your application services.
**Answer**: High-level business services do not depend on low-level DAO implementations. Instead, services depend on DAO interfaces (e.g., `BookDAO`). The concrete implementations (`BookDAOImpl`) are injected at runtime via constructors, decoupling business logic from database execution details.

### Q26: Describe the Strategy Pattern and its advantages in the report export features.
**Answer**: The Strategy pattern encapsulates algorithms into interchangeable classes. If we need to support multiple report export formats (CSV, PDF, JSON), we define a common interface (`ReportExporter`). We can then add support for new formats by creating new exporter classes, without modifying the core reporting service.

### Q27: How is the Template Method pattern used to reduce JDBC boilerplate?
**Answer**: Common JDBC query routines (opening statements, binding parameters, iterating results, catching SQLExceptions, and cleaning up resources) are defined in a base template class `AbstractJdbcDAO`. Concrete subclasses only implement mapping methods (e.g., `mapRow(ResultSet rs)`), significantly reducing code duplication.

---

## Part 5: Concurrency, Thread Safety, & Session Cache

### Q28: How do you achieve thread safety in your `SessionManager` cache?
**Answer**: The session cache is backed by a `ConcurrentHashMap` which uses fine-grained bucket locking to allow concurrent read and write operations. The session tokens are generated using cryptographically secure random generators (`SecureRandom`) to prevent session hijacking.

### Q29: What is the difference between `HashMap` and `ConcurrentHashMap` in Java?
**Answer**:
- **HashMap** is not thread-safe. Concurrent modifications can corrupt internal table structures, potentially causing infinite loops or data loss.
- **ConcurrentHashMap** is thread-safe. It allows concurrent read operations without locking, and synchronizes write operations on individual hash buckets rather than locking the entire map.

### Q30: What is thread-local storage, and when should you use it?
**Answer**: Thread-local storage (`ThreadLocal`) provides separate variable instances for each executing thread. It is ideal for binding state associated with a thread's execution context, such as user session data or active database transactions.

### Q31: How do you prevent memory leaks when using `ThreadLocal`?
**Answer**: Thread-local variables can create memory leaks if not cleared, particularly in thread-pooling environments (like web servers) where threads are reused. We prevent this by calling `ThreadLocal.remove()` in a `finally` block when the transaction terminates.

### Q32: What is the volatile keyword in Java, and when is it used?
**Answer**: The `volatile` keyword tells the JVM that writes to a variable must be written directly to main memory, and reads must fetch values directly from main memory. This ensures changes made by one thread are immediately visible to other threads, preventing caching discrepancies.

---

## Part 6: Enterprise Security & Auth

### Q33: Why is BCrypt preferred over SHA-256 for password hashing?
**Answer**: SHA-256 is a fast cryptographic hashing algorithm designed for speed. This makes it vulnerable to brute-force attacks. BCrypt uses a configurable work factor (salt rounds) that increases hashing execution time, making offline brute-force attacks computationally expensive.

### Q34: What is a cryptographic salt, and why is it necessary?
**Answer**: A salt is random data combined with a plaintext password before hashing. Salting ensures that identical passwords produce unique hashes, protecting against rainbow table attacks (pre-compiled lists of hashes for common passwords).

### Q35: How does your brute-force lockout logic work?
**Answer**: The login tracker keeps an in-memory counter of failed attempts per username. If attempts reach 5, the username is blocked. The block expires automatically after 30 minutes, or can be cleared upon a successful login.

### Q36: How does the application prevent Session Hijacking?
**Answer**: Session IDs are generated using a cryptographically secure random number generator (`SecureRandom`). The tokens are long, high-entropy strings, making session ID prediction or brute-forcing impossible.

### Q37: What is Role-Based Access Control (RBAC), and how is it implemented?
**Answer**: RBAC restricts application features based on the user's role. During UI routing, the session manager validates the active user's role (`STUDENT`, `LIBRARIAN`, `ADMIN`) before allowing menu selections to execute.

---

## Part 7: Automated Testing & Mocking

### Q38: Why do we use interface-based injection instead of concrete class mocking?
**Answer**: Mocking concrete classes requires bytecode manipulation at runtime, which can cause compatibility issues on newer JVM versions. Mocking interfaces uses JDK dynamic proxies, which run natively on any JVM.

### Q39: What is the difference between a Mock, a Spy, and a Stub?
**Answer**:
- **Mock**: A simulated object with pre-programmed expectations that can verify interactions.
- **Stub**: Provides simple, canned responses to method calls during execution.
- **Spy**: A partial mock that wraps a real object, delegating calls to the real instance while tracking interactions.

### Q40: How do you configure JUnit 5 and Mockito to verify exceptions?
**Answer**: We use AssertJ's `assertThatThrownBy` to verify expected exceptions:
```java
assertThatThrownBy(() -> service.borrowBook(1L, 1L))
    .isInstanceOf(BusinessRuleViolationException.class)
    .hasMessageContaining("Suspended users are blocked");
```
This cleanly asserts both the exception type and the details of the error message.

### Q41: Explain how you mock void methods using Mockito.
**Answer**: To configure void methods to throw exceptions or execute custom behavior, we use `doThrow()` or `doAnswer()` syntax:
```java
doThrow(new DatabaseException("DB Error")).when(bookDAO).deleteById(anyLong());
```

### Q42: What is code coverage, and how does JaCoCo gather it?
**Answer**: Code coverage measures the percentage of code executed by the test suite. JaCoCo injects bytecode probes at runtime or compile-time to track which branches, lines, and instructions are executed during test runs.

---

## Part 8: Logging, Architecture, & Finalization

### Q43: Why is Log4j2 preferred over Standard Out?
**Answer**: Logging to standard out (`System.out.println`) is synchronous and blocks thread execution, impacting performance. Log4j2 supports asynchronous log writing, multiple log outputs (console, file), and allows filtering logs by severity levels (`DEBUG`, `INFO`, `ERROR`).

### Q44: Explain the difference between `log4j2.xml` console and file rolling log configuration.
**Answer**:
- **Console Appender**: Logs warnings and errors to the terminal in real-time.
- **File Rolling Appender**: Writes detailed logs to a file. It rolls log files (archives them and starts a new file) based on size (e.g., 10MB) or time (daily) limits, preventing disk space saturation.

### Q45: How did you design validation exception handling to protect credentials?
**Answer**: We ensure that user credentials (such as passwords or hashes) are never logged. Exception classes only return generic error messages (e.g., "Invalid username or password") to prevent leaking credentials to application logs.

### Q46: What is a checklist manifest file in software releases?
**Answer**: A checklist manifest (e.g., `task.md`) tracks features, testing results, and deployment checklists. It ensures consistent, verifiable build quality before releasing software.

### Q47: Describe how the MVC pattern is applied in a console application.
**Answer**:
- **Model**: Domain entities (`Book.java`, `User.java`) containing state.
- **View**: Console rendering classes (`LibrarianMenu.java`) managing display outputs.
- **Controller**: Service orchestration classes (`BookServiceImpl.java`) updating model state based on user inputs.

### Q48: What is Git Gitattributes, and why is it important for teams?
**Answer**: `.gitattributes` defines custom file configurations. By setting `* text=auto` and specifying newline parameters (`eol=lf`), we prevent file encoding and line ending conflicts when developers work across different operating systems (Windows, macOS, Linux).

### Q49: Why is dependabot configuration important in production?
**Answer**: Dependabot automates dependency management by checking for outdated libraries and security vulnerabilities, opening pull requests automatically to patch dependencies and reduce security risks.

### Q50: How do you evaluate the scalability of a JDBC-based Core Java application?
**Answer**: We assess scalability by analyzing:
1. **Database Connections**: Tuning the HikariCP pool size to match database engine capacity.
2. **Query Performance**: Using indexes to ensure query times scale logarithmically ($O(\log N)$) rather than linearly ($O(N)$) as data volumes grow.
3. **Application State**: Keeping the service tier stateless, allowing us to scale the application horizontally behind a load balancer.
