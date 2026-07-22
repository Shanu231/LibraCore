package com.libracore.database;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Interface defining the basic database connection acquisition behavior.
 * Promotes low-level decoupling for mocking and unit testing.
 */
public interface ConnectionProvider {

    /**
     * Acquires a database connection.
     *
     * @return a JDBC {@link Connection} resource.
     * @throws SQLException if connection retrieval fails.
     */
    Connection getConnection() throws SQLException;
}
