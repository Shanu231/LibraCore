package com.libracore.database;

import com.libracore.exception.DatabaseException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

/**
 * Validates database connectivity and verifies the presence of required schema structures
 * on application bootstrapping.
 */
public final class DatabaseInitializer {

    private static final Logger logger = LogManager.getLogger(DatabaseInitializer.class);

    private static final String[] REQUIRED_TABLES = {
        "categories",
        "books",
        "users",
        "borrow_transactions",
        "reservations",
        "waitlist",
        "fine_payments",
        "audit_logs"
    };

    private DatabaseInitializer() {
        // Prevent instantiation
    }

    /**
     * Bootstraps database configurations, validates connectivity, and verifies tables.
     * Throws DatabaseException if checks fail.
     */
    public static void initialize() {
        logger.info("Initializing database integrity checks...");
        try (Connection connection = ConnectionPool.getInstance().getConnection()) {
            logger.info("Database connection established successfully. Catalog: {}", connection.getCatalog());
            
            // Validate required tables exist
            validateSchema(connection);
            
            logger.info("Database infrastructure and schema verified successfully. Ready for operations.");
        } catch (SQLException e) {
            logger.fatal("Database connectivity validation failed. Please check configurations.", e);
            throw new DatabaseException("Failed to complete database initialization phase due to connectivity check failures", e);
        }
    }

    private static void validateSchema(Connection connection) throws SQLException {
        DatabaseMetaData metaData = connection.getMetaData();
        Set<String> tableNames = new HashSet<>();

        // Fetch tables from database metadata
        try (ResultSet rs = metaData.getTables(connection.getCatalog(), null, "%", new String[]{"TABLE"})) {
            while (rs.next()) {
                String name = rs.getString("TABLE_NAME");
                if (name != null) {
                    tableNames.add(name.toLowerCase());
                }
            }
        }

        boolean validationFailed = false;
        for (String requiredTable : REQUIRED_TABLES) {
            if (!tableNames.contains(requiredTable.toLowerCase())) {
                logger.error("Database schema validation failed: Required table '{}' is missing.", requiredTable);
                validationFailed = true;
            } else {
                logger.debug("Database schema validation: Table '{}' verified.", requiredTable);
            }
        }

        if (validationFailed) {
            logger.fatal("Required database structures are missing. Please execute resource schema.sql to initialize the schema.");
            throw new DatabaseException("Database schema validation failed: Missing one or more required tables.");
        }
    }
}
