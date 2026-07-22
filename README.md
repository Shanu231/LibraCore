# LibraCore Enterprise

[![Build Status](https://github.com/libracore/libracore/workflows/Java%20CI%20with%20Maven/badge.svg)](https://github.com/libracore/libracore/actions)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Java Version](https://img.shields.io/badge/Java-25-blue.svg)](https://jdk.java.net/25/)
[![Database](https://img.shields.io/badge/Database-MySQL%208.0-orange.svg)](https://www.mysql.com/)

An enterprise-grade, portfolio-quality Library Management System built from the ground up using **Core Java 25**, **JDBC**, **MySQL 8**, **HikariCP**, and **Log4j2**. 

LibraCore exhibits clean software engineering patterns, custom database transactions context managers, robust user authentication (BCrypt), fine-grained role authorization, automatic late-return penalty calculations, and an interactive Console User Interface.

---

## Software Architecture

LibraCore implements a strict **Clean Layered Architecture** with unidirectional dependency flows:

```mermaid
graph TD
    UI[Presentation Layer: Console CLI] --> AppService[Authentication & Session Cache Managers]
    AppService --> BizService[Business Service Layer: Rules & Transaction Boundaries]
    BizService --> DAO[Data Access Object Layer: PreparedStatements]
    DAO --> DB[(MySQL 8 Database / HikariCP Pool)]
    
    style UI fill:#f9f,stroke:#333,stroke-width:2px
    style BizService fill:#bbf,stroke:#333,stroke-width:2px
    style DAO fill:#dfd,stroke:#333,stroke-width:2px
    style DB fill:#fdb,stroke:#333,stroke-width:2px
```

### Layer Responsibilities
1. **Presentation Layer (`com.libracore.ui`)**: Manages inputs via Scanner helpers, renders ANSI colored displays, prints tabular alignments, and routes commands based on session roles.
2. **Security & Session Layer (`com.libracore.security`)**: Protects passwords with salted BCrypt hashes, blocks suspicious user logouts, monitors active threads sessions, and intercepts unauthorized commands.
3. **Business Service Layer (`com.libracore.service`)**: Orchestrates business constraints (e.g., maximum borrow limit counts, unpaid balance locks), schedules transaction boundaries, maps entities, and aggregates CSV catalog reports.
4. **DAO Persistence Layer (`com.libracore.dao`)**: Translates relational records into java objects using PreparedStatements. Extends generic helper templates to avoid duplicate connection boilerplates.
5. **Database Layer**: Leverages HikariCP connection pools for thread-safe concurrent connections. Enforces table validations, primary/foreign key mappings, and indexes.

---

## Design Patterns Used

* **DAO (Data Access Object) Pattern**: Decouples domain services from raw database operations.
* **Template Method**: Standardizes common SQL execution and result mappings inside `AbstractJdbcDAO.java`.
* **Builder Pattern**: Enforces valid compilation properties on domain models using builder classes (e.g. `Book.Builder`).
* **Strategy Pattern**: Promotes pluggable book catalog searches based on ISBN, title, or authors.
* **Singleton Pattern**: Guarantees single thread-safe instances for connection pools and session caches.
* **Command Pattern**: Encapsulates UI actions as separate executable commands for extensible menus.

---

## Database ER Diagram

```mermaid
erDiagram
    CATEGORIES ||--o{ BOOKS : classifies
    BOOKS ||--o{ BORROW_TRANSACTIONS : "borrowed in"
    BOOKS ||--o{ RESERVATIONS : "reserved in"
    BOOKS ||--o{ WAITLIST : "waitlisted in"
    USERS ||--o{ BORROW_TRANSACTIONS : performs
    USERS ||--o{ RESERVATIONS : holds
    USERS ||--o{ WAITLIST : joins
    USERS ||--o{ AUDIT_LOGS : triggers
    BORROW_TRANSACTIONS ||--o{ FINE_PAYMENTS : accrues
```

---

## Technology Stack

- **Language**: Core Java 25 (record syntax, pattern matching, collections enhancements)
- **Database Connection Pooling**: HikariCP (optimized performance and leak tracking)
- **RDBMS**: MySQL 8.0+
- **Logging**: Log4j2 (asynchronous file rolling logger configurations)
- **Authentication**: org.mindrot.jbcrypt (BCrypt cryptography)
- **Report Engine**: Apache Commons CSV
- **Testing**: JUnit 5, Mockito, AssertJ, and JaCoCo coverage reports

---

## Installation & Local Setup

### 1. Prerequisites
- **JDK 25** installed and configured in your environment variables.
- **Maven 3.8+** installed.
- **MySQL 8.0+** running locally or remotely.

### 2. Database Schema Initialization
Connect to your local MySQL instance and load the schema script (which automatically includes seed data):
```sql
CREATE DATABASE IF NOT EXISTS libracore_db;
USE libracore_db;

-- Run schema creation and seeding script
SOURCE src/main/resources/schema.sql;
```

### 3. Connection Configuration
Configure your database properties inside the project resource folder:
Create or edit `src/main/resources/database.properties`:
```properties
database.url=jdbc:mysql://localhost:3306/libracore_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
database.username=your_mysql_username
database.password=your_mysql_password
database.pool.size.max=10
database.pool.size.min=2
database.pool.timeout.connection=30000
database.pool.timeout.idle=600000
database.pool.lifetime.max=1800000
database.pool.leak.detection=2000
```

### 4. Compiling the Application
Run Maven compiler targets from the repository root:
```bash
mvn clean compile
```

### 5. Running the Application
Launch the application main launcher:
```bash
mvn exec:java -Dexec.mainClass="com.libracore.App"
```

### 6. Executing Tests & Coverage
Run test cases and verify coverage:
```bash
mvn clean test
mvn jacoco:report
```
The test coverage report will be generated at `target/site/jacoco/index.html`.

---

## User Interface Demo

The application boots directly into a command line interface menu. Below is a layout preview:

```text
================================================================================
                    L I B R A C O R E   E N T E R P R I S E
================================================================================
 1. Login
 2. Search Books
 3. Exit
--------------------------------------------------------------------------------
Enter your choice: 
```

Upon authenticating as a student or librarian, menus dynamically update to display role-based operations (e.g., inventory catalog adjustments for librarians, or reservations checks for students).

---

## Future Roadmap

1. **Spring Boot Migration**: Migrate dependencies to Spring Boot 3.x and swap JDBC layers for Spring Data JPA.
2. **REST API Endpoint Expositions**: Expose core CRUD systems as JSON REST APIs using Spring Web controllers.
3. **Web UI Dashboard**: Build a React dashboard to interface with the REST API.
4. **OAuth2 Integration**: Support login via GitHub and Google credentials.

---

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
