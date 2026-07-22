# Professional Resume & Portfolio Content

This document provides copy-pasteable, ATS-optimized descriptions of the LibraCore Enterprise project for your professional resume, LinkedIn profile, or personal portfolio.

---

## 1. Resume Bullet Points (ATS-Optimized)

**Software Engineer / Backend Developer**

* **Architected and developed LibraCore Enterprise**, a high-performance library management system using **Core Java 25, JDBC, and MySQL 8**, following clean layered architecture and SOLID principles.
* **Designed a custom thread-local Transaction Manager** utilizing Java `ThreadLocal` contexts to bind active connections, facilitating declarative-style transactional rollback and commit controls at the Business Service layer.
* **Implemented connection pooling with HikariCP**, tuning pool sizing, leakage thresholds, and connection timeouts, achieving sub-millisecond query execution speeds under concurrent loads.
* **Integrated robust security protocols**, including salted **BCrypt password hashing** and a thread-safe **in-memory Session Manager** to prevent unauthorized access and enforce Role-Based Access Control (RBAC).
* **Built an automated lockout engine** using a transient tracker that temporarily locks user accounts for 30 minutes after 5 consecutive login failures, reducing vulnerability to brute-force attacks.
* **Wrote a comprehensive unit and integration testing suite** (44+ tests) using **JUnit 5, Mockito, and AssertJ**, refactoring codebase configurations to leverage interface decoupling and maintaining a **JaCoCo code coverage target of 85%+**.
* **Developed reporting pipelines** using Apache Commons CSV to export real-time dashboard analytics and catalog logs, optimizing data compilation pipelines.
* **Established repository standards** by creating GitHub Actions workflows (CI), Dependabot security schedules, and configuring uniform formatting parameters with EditorConfig.

---

## 2. Tech Stack Keywords (For Skills Section)

* **Languages**: Core Java 25 (Record types, Pattern Matching, Stream API)
* **Databases & Pooling**: MySQL 8.0, SQL Normalization (3NF), HikariCP, Database Indexing
* **Security & Auth**: Cryptographic Hashing (BCrypt), Session Management, Role-Based Access Control (RBAC)
* **Testing & Quality**: JUnit 5, Mockito, AssertJ, JaCoCo, Git, GitHub Actions (CI/CD)
* **Utilities & Logs**: Apache Commons CSV, Log4j2, EditorConfig

---

## 3. LinkedIn / Portfolio Description

**LibraCore Enterprise — Open Source Library Management System**

I recently designed and built **LibraCore Enterprise**, a portfolio-quality library circulation system engineered using Core Java 25 and MySQL 8. The goal of this project was to implement enterprise backend patterns (Clean Layered Architecture, Generic DAOs, and Programmatic Transactions) entirely within Core Java, without relying on Spring Boot or JPA frameworks.

**Key Technical Achievements:**
* **Custom Transactions**: Built a custom programmatic transaction boundary manager that binds database connections to active threads (`ThreadLocal`), allowing atomic commits and rollbacks at the Business Service layer.
* **Enterprise Security**: Implemented salt-protected BCrypt password hashing, session caching, and brute-force lockout safety nets.
* **Optimized Database Pools**: Configured HikariCP to support fast connection allocations and implemented strict relational indices (B-Trees) on search-heavy columns.
* **Robust Automated Testing**: Achieved a clean test suite with 44+ tests using JUnit 5 and Mockito.

Check out the code and architectural diagrams here: [GitHub Link]
