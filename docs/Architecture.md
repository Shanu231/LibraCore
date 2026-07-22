# LibraCore Software Architecture Specification

This document provides a detailed specification of the architecture, design choices, dependency rules, UML workflow diagrams, and future roadmap for LibraCore Enterprise.

---

## 1. High-Level Architecture Overview

LibraCore follows a strict **Layered Clean Architecture**. There are no framework dependencies for dependency injection (such as Spring) or object-relational mapping (such as Hibernate), meaning the entire system relies on Core Java abstractions, interfaces, and design patterns.

### Architectural Rules
* **Dependency Rule**: Dependencies flow in one direction—from the outer layer (Presentation) towards the inner database layers. Outer layers can call inner layers, but inner layers must never import or possess knowledge of outer layers.
* **Database Isolation**: No SQL statements or connection pool metrics exist outside the Data Access Object (DAO) layer and Transaction Utility packages.
* **Validation Separation**: The Domain models (e.g. `Book.java`) validate their own object fields integrity. The Presentation layer validates scanner console formats (e.g., matching a menu number). The Service layer orchestrates complex multi-entity domain constraints.

```mermaid
graph LR
    subgraph Presentation Layer
        CLI[Librarian & Student CLI Navigation]
    end

    subgraph Service & Security Layer
        Svc[Business Services impl]
        Auth[BCrypt Auth & Session Manager]
    end

    subgraph Data Access Layer
        DAO[GenericDAO / PreparedStatements]
        TM[TransactionManager ThreadLocal]
    end

    subgraph Database Layer
        Hikari[HikariCP Connection Pool]
        MySQL[(MySQL 8 Database)]
    end

    CLI --> Auth
    Auth --> Svc
    Svc --> TM
    TM --> DAO
    DAO --> Hikari
    Hikari --> MySQL
```

---

## 2. Layer Responsibilities

### Presentation Layer (`com.libracore.ui`)
* **Role**: Direct CLI output writing and keyboard input scanner management.
* **Component Patterns**: Combines command-driven menus ([LibrarianMenu.java](file:///c:/Users/user/OneDrive/Desktop/LibraCore/src/main/java/com/libracore/ui/menu/LibrarianMenu.java)) with unified console formatting helper frameworks.
* **Boundary Rules**: Renders screens based on the user's role and session details. Catch business/validation exceptions and print formatted warnings (with ANSI colors) rather than letting stack traces crash execution.

### Service Layer (`com.libracore.service` & `com.libracore.security`)
* **Role**: Core application orchestration, business policy validations, session lifetimes management, and transaction boundary coordination.
* **Component Patterns**: Programmatic transaction executions wrapped in callback wrappers via the `TransactionManager`.
* **Boundary Rules**: Serves as the gateway to persistence layers. Services NEVER accept raw `Connection` objects or return raw JDBC result sets. They only accept and return validated domain model entities.

### Data Access Layer (`com.libracore.dao`)
* **Role**: SQL query mapping and low-level data transfers.
* **Component Patterns**: Extends `AbstractJdbcDAO` using the **Template Method** pattern to remove duplicate database statement preparations and connection releases.
* **Boundary Rules**: Exposes operations solely via clean interfaces (e.g., `BookDAO.java`). Queries must be executed using `PreparedStatement` parameters to prevent SQL injection vulnerabilities.

---

## 3. Detailed UML Workflows

### Authentication Workflow Sequence

```mermaid
sequenceDiagram
    autonumber
    actor User as Client (CLI Scanner)
    participant AuthSvc as AuthenticationServiceImpl
    participant LoginTracker as LoginAttemptService (Real Tracker)
    participant UserDAO as UserDAOImpl
    participant SessionMgr as SessionManager (In-Memory Cache)

    User->>AuthSvc: login(username, rawPassword)
    AuthSvc->>LoginTracker: isBlocked(username)
    alt is Blocked (Attempts >= 5)
        LoginTracker-->>AuthSvc: true
        AuthSvc-->>User: throw AuthenticationException (Locked Account)
    else is Not Blocked
        LoginTracker-->>AuthSvc: false
        AuthSvc->>UserDAO: findByUsername(username)
        UserDAO-->>AuthSvc: return Optional<User>
        alt User Not Found
            AuthSvc->>LoginTracker: loginFailed(username)
            AuthSvc-->>User: throw AuthenticationException (Invalid Credentials)
        else User Found
            AuthSvc->>AuthSvc: verify BCrypt hash match
            alt Password Mismatch
                AuthSvc->>LoginTracker: loginFailed(username)
                AuthSvc-->>User: throw AuthenticationException (Invalid Credentials)
            else Password Match
                AuthSvc->>LoginTracker: loginSucceeded(username)
                AuthSvc->>SessionMgr: createSession(user)
                SessionMgr-->>AuthSvc: return Session ID Token
                AuthSvc-->>User: return active Session DTO
            end
        end
    end
```

### Borrow Book Transaction Workflow

```mermaid
sequenceDiagram
    autonumber
    actor Client as CLI Client
    participant BorrowSvc as BorrowServiceImpl
    participant TM as TransactionManager
    participant UserDAO as UserDAOImpl
    participant BookDAO as BookDAOImpl
    participant BorrowDAO as BorrowTransactionDAOImpl
    participant Conn as JDBC Connection Context

    Client->>BorrowSvc: borrowBook(userId, bookId)
    BorrowSvc->>TM: execute(TransactionCallback)
    TM->>TM: beginTransaction()
    Note over TM,Conn: ThreadLocal connection bound with autoCommit=false
    
    TM->>UserDAO: findById(userId)
    UserDAO-->>TM: return User
    TM->>BookDAO: findById(bookId)
    BookDAO-->>TM: return Book
    
    rect rgb(240, 240, 255)
        Note over BorrowSvc: Business Rules Validations
        alt User Suspended OR Fine Owed OR Active Loans >= 5 OR Stock == 0
            BorrowSvc-->>TM: throw BusinessRuleViolationException
            TM->>TM: rollback()
            Note over TM,Conn: autoCommit=true, close connection
            TM-->>Client: bubble validation exception
        end
    end

    BorrowSvc->>BookDAO: update(decremented Book copies)
    BorrowSvc->>BorrowDAO: save(new BorrowTransaction record)
    TM-->>TM: commit()
    Note over TM,Conn: autoCommit=true, close connection
    BorrowSvc-->>Client: return BorrowTransaction DTO
```

---

## 4. Key Design Decisions

### Programmatic Transaction Boundary Management
Without Spring `@Transactional` AOP (Aspect-Oriented Programming) proxy contexts, a programmatic thread-local strategy was designed:
* **The Problem**: A business service method often needs to run multiple DAO queries as a single atomic unit. Passing `Connection` objects explicitly as method arguments breaks encapsulation and leaks JDBC logic to services.
* **The Solution**: Designed [TransactionManager.java](file:///c:/Users/user/OneDrive/Desktop/LibraCore/src/main/java/com/libracore/database/TransactionManager.java) wrapping a private `ThreadLocal<Connection>`.
* **Execution**:
  ```java
  TransactionManager.execute(() -> {
      bookDAO.update(book);
      borrowTransactionDAO.save(tx);
      return tx;
  });
  ```
  `TransactionManager` binds a pooled connection to the thread-local instance, disabling `autoCommit`. All child DAOs query `TransactionManager.getConnection()` to reuse the same connection context, and when the callback completes, the connection is committed and released safely.

### Concurrency and Thread Safety
* **Connection Pooling**: HikariCP handles resource isolation, ensuring concurrent application worker threads retrieve isolated database sessions.
* **Session Cache Manager**: The session state cache uses thread-safe mappings (e.g. `ConcurrentHashMap`) to support concurrent session lookup and invalidation routines safely.

---

## 5. Future Roadmap: Migration to Spring Boot 3.x

To scale LibraCore into a high-availability cloud microservice, we have designed the following Spring Boot migration path:

1. **Dependency Injection Configuration**: Replace the custom singletons and DAOs Factories with Spring core IoC container annotations (`@Repository`, `@Service`, `@Component`, `@Autowired`).
2. **Persistence Refactoring**: Swap `AbstractJdbcDAO` implementations with **Spring Data JPA** interfaces (`JpaRepository<Book, Long>`). Map classes directly using JPA `@Entity` metadata instead of using manual result mapper parsing loops.
3. **Transaction Management**: Delete `TransactionManager` helper classes and utilize Spring's declarative `@Transactional` annotations on service methods.
4. **REST API Controller Exposures**: Implement a Spring Web MVC controller tier to expose resources as JSON APIs:
   ```java
   @RestController
   @RequestMapping("/api/books")
   public class BookController {
       @Autowired
       private BookService bookService;

       @PostMapping
       @PreAuthorize("hasRole('LIBRARIAN')")
       public ResponseEntity<Book> addBook(@RequestBody @Valid BookDTO dto) {
           return ResponseEntity.ok(bookService.addBook(dto.toEntity()));
       }
   }
   ```
5. **Security Integration**: Refactor custom BCrypt validators and Session management classes to use **Spring Security** and JSON Web Tokens (JWT) with filters.
