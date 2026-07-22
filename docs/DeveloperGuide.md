# LibraCore Developer Guide

Welcome to the LibraCore developer documentation. This guide details local environment setups, project structures, development guidelines, and patterns for extending the library management system.

---

## 1. Local Environment Setup

Ensure your workstation meets the following prerequisites:
- **Java SE Development Kit (JDK) 21**
- **Apache Maven 3.8+**
- **MySQL Server 8.0+**

### Step-by-Step Setup
1. **Clone the repository**:
   ```bash
   git clone https://github.com/libracore/libracore.git
   cd libracore
   ```
2. **Initialize MySQL Schema**:
   - Log into your local MySQL command line or client:
     ```sql
     CREATE DATABASE IF NOT EXISTS libracore_db;
     ```
   - Run the schema script (which automatically includes seed data):
     ```bash
     mysql -u your_username -p libracore_db < src/main/resources/schema.sql
     ```
3. **Configure Connection Settings**:
   - Open [database.properties](file:///c:/Users/user/OneDrive/Desktop/LibraCore/src/main/resources/database.properties) and update the credentials:
     ```properties
     database.url=jdbc:mysql://localhost:3306/libracore_db?useSSL=false&serverTimezone=UTC
     database.username=your_username
     database.password=your_password
     ```
4. **Compile and Run Tests**:
   ```bash
   mvn clean test
   ```

---

## 2. Folder & Package Structure

The repository structure follows a standard Maven layout:

```text
LibraCore/
├── .github/                       # GitHub Actions workflow & issue templates
├── docs/                          # Architectural and developer guides
├── src/
│   ├── main/
│   │   ├── java/com/libracore/
│   │   │   ├── dao/               # Data Access Object interfaces & implementations
│   │   │   ├── database/          # Connection pool configurations & transaction utilities
│   │   │   ├── exception/         # Exception classes
│   │   │   ├── model/             # Domain entities & builders
│   │   │   ├── security/          # BCrypt cryptography, session cache & locks
│   │   │   ├── service/           # Business services contracts & implementations
│   │   │   ├── ui/                # Interactive Console CLI navigation layers
│   │   │   │   └── menu/          # Submenus for Student, Admin, and Librarian
│   │   │   └── validation/        # Central domain validations
│   │   └── resources/             # database.properties, log4j2 configs & schemas
│   └── test/java/com/libracore/   # JUnit 5 & Mockito test suites
├── pom.xml                        # Maven dependencies & plugins configuration
└── LICENSE                        # MIT License file
```

---

## 3. Git Branching Strategy

We enforce a **Git Flow** branching model to manage changes:

- **`main`**: Production-ready release branch. Never push directly to `main`.
- **`develop`**: Integration branch for pre-release features.
- **`feature/*`**: Short-lived branches created off `develop` for specific features. Merge back into `develop` via Pull Requests.
- **`bugfix/*`**: Short-lived branches created off `develop` to resolve issues or bugs.

---

## 4. Coding & Naming Conventions

* **Indentation**: 4 spaces for Java; 2 spaces for Markdown, XML, and YAML.
* **Imports**: Group imports (standard libraries first, third-party libraries next, local project packages last). Avoid using wildcards (`import java.util.*`).
* **Clean Code Guidelines**:
  - Keep methods focused (aim for fewer than 30 lines).
  - Use clear, descriptive parameter and variable names (e.g., use `dueDateTime` instead of `d`).
  - Document public APIs using Javadocs.
  - Never print logs directly to `System.out` or `System.err`; use the configured Log4j2 `Logger` instance.

---

## 5. Guide: Adding a New DAO

When adding persistence operations for a new domain entity (e.g., `LibraryBranch`):

1. **Create the Model**:
   - Create a class `LibraryBranch` in the `com.libracore.model` package.
   - Use the **Builder Pattern** for clean object instantiation.
2. **Define the DAO Interface**:
   - Create `LibraryBranchDAO` in `com.libracore.dao` extending `GenericDAO<LibraryBranch, Long>`.
3. **Implement the DAO**:
   - Create `LibraryBranchDAOImpl` in `com.libracore.dao.impl` extending `AbstractJdbcDAO`.
   - Implement query execution templates using prepared statements:
     ```java
     @Override
     public LibraryBranch save(LibraryBranch branch) {
         String sql = "INSERT INTO library_branches (name, address) VALUES (?, ?)";
         // Use template helper methods to run update queries
         long id = executeInsert(sql, branch.getName(), branch.getAddress());
         return new LibraryBranch.Builder().id(id).name(branch.getName()).build();
     }
     ```
4. **Register in Factory**:
   - If using a DAO Factory layer, register the new DAO to support clean dependencies management.

---

## 6. Guide: Adding a New Service

To expose new business logic (e.g., `BranchService`):

1. **Define the Interface**:
   - Create `BranchService` in `com.libracore.service`.
2. **Implement the Service**:
   - Create `BranchServiceImpl` in `com.libracore.service.impl`.
   - Dependency inject required DAOs via constructor injection.
   - Enforce business rules and manage transactions using the `TransactionManager`:
     ```java
     @Override
     public void registerBranch(BranchDTO dto) {
         // Validate input
         Validator.validateName(dto.getName());
         
         TransactionManager.execute(() -> {
             if (branchDAO.existsByName(dto.getName())) {
                 throw new DuplicateEntityException("Branch name already registered.");
             }
             branchDAO.save(dto.toEntity());
             return null;
         });
     }
     ```
3. **Unit Tests**:
   - Add unit tests in `src/test/java/com/libracore/service/test/BranchServiceTest.java`. Mock the DAO dependencies using Mockito.
