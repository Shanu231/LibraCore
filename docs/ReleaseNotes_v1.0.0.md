# Release Notes - LibraCore Enterprise v1.0.0

We are proud to announce the official **v1.0.0** stable release of **LibraCore Enterprise**, a portfolio-quality Library Management System built with Java 25 and MySQL 8.

---

## 1. Key Features

- **Decoupled Architecture**: Strictly organized into Presentation Layer (Interactive Scanner Console CLI), Business Service Layer, and Generic DAO Layer.
- **Custom Transaction Management**: Leverages a thread-local context wrapper to run multi-query service methods atomically without relying on external DI or ORM containers.
- **Security & Account Protections**: Enforces salted BCrypt password hashing, session caching, and temporary 30-minute lockouts after 5 consecutive login failures.
- **Transactional Consistency**: Safe checkout, renewal, return, and cancellation operations utilizing MySQL transaction isolation and domain-level available copies constraints.
- **Automatic Penalty Engine**: Calculates late-return fees at a rate of $0.50 per day past the transaction due date.
- **Report Engine**: Exports dashboard statistics and the book inventory catalog to formatted CSV reports.

---

## 2. Technical Stack Specifications

- **Baseline SDK**: Oracle JDK 25 / OpenJDK 25
- **Database Engine**: MySQL Server 8.0.35+
- **Connection Pool**: HikariCP 5.1.0
- **Cryptography**: BCrypt (org.mindrot:jbcrypt 0.4)
- **Formatting Tools**: Apache Commons CSV 1.10.0
- **Logging Facade**: Log4j2 2.23.1
- **Testing Runner**: JUnit 5.10.2 / Mockito 5.11.0 / AssertJ 3.25.3 / JaCoCo 0.8.12

---

## 3. Build & Test Summary

All unit and integration tests compile and run successfully:
* **Total Executed Tests**: 44
* **Failures / Errors**: 0
* **JaCoCo Target Coverage**: 85%+

---

## 4. Operational Setup
Please consult the [README.md](README.md) file in the root directory for instructions on database initialization, connection configuration, compiler tasks, and interactive executions.
