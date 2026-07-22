# Contributing to LibraCore Enterprise

First off, thank you for taking the time to contribute! Contributions make the open-source community an amazing place to learn, inspire, and create.

We enforce professional enterprise coding standards and a structured lifecycle for code submission.

---

## Code of Conduct

By participating in this project, you agree to abide by our [Code of Conduct](CODE_OF_CONDUCT.md). Please report any violations or unacceptable behavior to the project maintainers.

---

## Development Workflow

1. **Fork the Repository**: Create a personal copy of the repository on GitHub.
2. **Clone Locally**: Clone your fork to your development workstation.
3. **Branch Strategy**: 
   - Never commit directly to the `main` branch.
   - Create feature branches off of the `develop` branch using a clean naming pattern:
     - `feature/feature-name` for new features
     - `bugfix/issue-description` for bug fixes
     - `docs/changes-description` for documentation edits
4. **Local Environment**:
   - Ensure you are running **Java 25** and **MySQL 8+**.
   - Configure your IDE to respect the formatting rules defined in the project's [.editorconfig](.editorconfig).
5. **Implement Changes**:
   - Write clean, self-documenting code.
   - Maintain the architectural integrity: Presentation Layer -> Service Layer -> DAO Layer.
   - Add unit tests validating all new methods, maintaining a target coverage of **85%+**.
6. **Verify Build**:
   - Run tests locally using Maven before pushing:
     ```bash
     mvn clean test
     ```
7. **Submit a Pull Request (PR)**:
   - Push your branch to your GitHub fork.
   - Open a PR targeting the `develop` branch of the upstream repository.
   - Complete all fields in the [Pull Request Template](.github/PULL_REQUEST_TEMPLATE.md).

---

## Java Coding Standards

- **Formatting**: Respect project indentation (4 spaces for Java, 2 spaces for XML/YAML).
- **Naming Conventions**:
  - Class names: CamelCase (e.g., `BookServiceImpl`)
  - Method/Variable names: mixedCase (e.g., `availableCopies`)
  - Constants: UPPER_SNAKE_CASE (e.g., `DEFAULT_MAX_POOL_SIZE`)
- **Exception Handling**:
  - Never suppress exceptions or catch raw `Exception` or `Throwable`.
  - Translate SQL exceptions into appropriate domain exceptions using custom unchecked types.
- **Resource Cleanup**: Always use try-with-resources blocks for JDBC statements, connection handles, and IO streams.
- **Concurrency**: Use thread-safe constructs (e.g., `ConcurrentHashMap`, thread-local variables) when managing state across concurrent contexts.
