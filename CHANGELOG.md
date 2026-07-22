# Changelog

All notable changes to the LibraCore Enterprise project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [1.0.0] - 2026-07-22

### Added
- **Core Domain & Entities**: Built clean entities representing `Book`, `User`, `Category`, `BorrowTransaction`, `Reservation`, `WaitlistEntry`, and `FinePayment` following clean separation patterns.
- **DAO Architecture**: Integrated generic template base patterns with custom database query executions (`BookDAOImpl`, `UserDAOImpl`, `BorrowTransactionDAOImpl`, etc.) supporting pagination, complex criteria filters, and sorting.
- **Transactions Management**: Built `TransactionManager` utilizing thread-local connection state containers to enable programmatic transactional rollbacks and commits at the Service layer boundaries.
- **Centralized Validation & Exceptions**: Enforced input validations (ISBN lengths, emails, strong passwords) and mapping structures for relational database exception classes.
- **Console UI Sub-System**: Designed a CLI command navigation network with colored outputs, ASCII loading indicators, and aligned data representations.
- **Authentication & Authorization**: Integrated secure RBAC mechanics with salt-secured BCrypt hashes, active Session caches, lockouts trackers, and credential policies.
- **Report Exports**: Integrated CSV generation workflows formatting active borrowing statistics and inventory indicators.
- **Testing Infrastructure**: Designed unit/integration mock testing setups using JUnit 5, Mockito, AssertJ, and JaCoCo.
- **Repository Automation**: Configured EditorConfig settings, Github build pipelines, pull templates, and dependabot configurations.

### Changed
- **Connection Mocking**: Refactored static `ConnectionPool` overrides inside business services tests to use lazily injected decoupled connection interfaces, ensuring safe unit testing executions under Java 26 JVMs.
- **ISBN Length validation**: Replaced formatted ISBN parameters in setup suites to conform with raw length validation models.
