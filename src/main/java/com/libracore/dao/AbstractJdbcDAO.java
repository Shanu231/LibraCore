package com.libracore.dao;

import com.libracore.database.TransactionManager;
import com.libracore.exception.DatabaseException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Base abstract class for JDBC-based Data Access Objects.
 * Contains shared connection close hooks that preserve active transaction contexts.
 */
public abstract class AbstractJdbcDAO {

    private static final Logger logger = LogManager.getLogger(AbstractJdbcDAO.class);

    /**
     * Resolves the current JDBC database connection.
     * Delegates connection lookup to the thread-bound transaction manager context.
     *
     * @return the resolved {@link Connection}.
     */
    protected Connection getConnection() {
        return TransactionManager.getConnection();
    }

    /**
     * Closes the connection resource if it is not part of an active transaction context.
     *
     * @param connection the JDBC connection to evaluate and close.
     */
    protected void closeConnection(Connection connection) {
        if (connection == null) {
            return;
        }
        if (TransactionManager.isTransactionActive()) {
            logger.debug("Active transaction context found. Skipping connection closure within DAO layer.");
            return;
        }
        try {
            if (!connection.isClosed()) {
                connection.close();
                logger.debug("Database connection released back to pool.");
            }
        } catch (SQLException e) {
            logger.error("Failed to release database connection back to pool", e);
            throw new DatabaseException("Failed to close JDBC connection resource", e);
        }
    }

    /**
     * Helper to safely close a Statement resource.
     *
     * @param statement the statement to close.
     */
    protected void closeStatement(Statement statement) {
        if (statement != null) {
            try {
                statement.close();
            } catch (SQLException e) {
                logger.warn("Encountered warning while closing SQL statement resource", e);
            }
        }
    }

    /**
     * Helper to safely close a ResultSet resource.
     *
     * @param resultSet the result set to close.
     */
    protected void closeResultSet(ResultSet resultSet) {
        if (resultSet != null) {
            try {
                resultSet.close();
            } catch (SQLException e) {
                logger.warn("Encountered warning while closing SQL ResultSet resource", e);
            }
        }
    }
}
