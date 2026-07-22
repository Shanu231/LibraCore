package com.libracore.database;

import com.libracore.exception.DatabaseException;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Manages database connection pool resources via HikariCP.
 * Implements a thread-safe Singleton using class loader initialization.
 */
public final class ConnectionPool implements ConnectionProvider, AutoCloseable {

    private static final Logger logger = LogManager.getLogger(ConnectionPool.class);
    private final HikariDataSource dataSource;

    private ConnectionPool() {
        logger.info("Initializing HikariCP connection pooling environment...");
        try {
            DatabaseConfig config = DatabaseConfig.getInstance();
            HikariConfig hikariConfig = new HikariConfig();

            // Load JDBC properties
            String jdbcUrl = config.getProperty(DatabaseProperties.URL);
            String username = config.getProperty(DatabaseProperties.USERNAME);
            String password = config.getProperty(DatabaseProperties.PASSWORD);

            if (jdbcUrl == null || username == null || password == null) {
                logger.error("Database connection configuration credentials missing or invalid.");
                throw new DatabaseException("Database url, username, and password credentials must not be null.");
            }

            hikariConfig.setJdbcUrl(jdbcUrl);
            hikariConfig.setUsername(username);
            hikariConfig.setPassword(password);

            // Load pooling properties with defaults
            hikariConfig.setMaximumPoolSize(config.getIntProperty(
                    DatabaseProperties.MAX_POOL_SIZE, DatabaseConstants.DEFAULT_MAX_POOL_SIZE));
            hikariConfig.setMinimumIdle(config.getIntProperty(
                    DatabaseProperties.MIN_IDLE, DatabaseConstants.DEFAULT_MIN_IDLE));
            hikariConfig.setConnectionTimeout(config.getLongProperty(
                    DatabaseProperties.CONNECTION_TIMEOUT, DatabaseConstants.DEFAULT_CONN_TIMEOUT_MS));
            hikariConfig.setIdleTimeout(config.getLongProperty(
                    DatabaseProperties.IDLE_TIMEOUT, DatabaseConstants.DEFAULT_IDLE_TIMEOUT_MS));
            hikariConfig.setMaxLifetime(config.getLongProperty(
                    DatabaseProperties.MAX_LIFETIME, DatabaseConstants.DEFAULT_MAX_LIFETIME_MS));
            hikariConfig.setLeakDetectionThreshold(config.getLongProperty(
                    DatabaseProperties.LEAK_DETECTION_THRESHOLD, DatabaseConstants.DEFAULT_LEAK_DETECTION_MS));

            // Optimizing settings for MySQL
            hikariConfig.addDataSourceProperty("cachePrepStmts", "true");
            hikariConfig.addDataSourceProperty("prepStmtCacheSize", "250");
            hikariConfig.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
            hikariConfig.addDataSourceProperty("useServerPrepStmts", "true");

            this.dataSource = new HikariDataSource(hikariConfig);
            logger.info("HikariCP Connection Pool successfully initialized. Active pool size limits: max={}, min={}",
                    hikariConfig.getMaximumPoolSize(), hikariConfig.getMinimumIdle());
        } catch (Exception e) {
            logger.fatal("Critical failure encountered while setting up HikariCP data source.", e);
            throw new DatabaseException("Could not initialize HikariCP connection pool", e);
        }
    }

    private static class PoolHolder {
        private static final ConnectionPool INSTANCE = new ConnectionPool();
    }

    /**
     * Obtains the thread-safe singleton instance of the connection pool.
     *
     * @return the connection pool instance.
     */
    public static ConnectionPool getInstance() {
        return PoolHolder.INSTANCE;
    }

    /**
     * Acquires a database connection from the Hikari pool.
     *
     * @return a database connection.
     */
    @Override
    public Connection getConnection() {
        try {
            logger.debug("Borrowing connection from Hikari pool...");
            Connection connection = dataSource.getConnection();
            logger.debug("Connection borrowed successfully from pool.");
            return connection;
        } catch (SQLException e) {
            logger.error("Failed to borrow connection resource from pool", e);
            throw new DatabaseException("Failed to acquire connection from database pool", e);
        }
    }

    /**
     * Closes the connection pool and releases all database connections.
     */
    @Override
    public void close() {
        logger.info("Shutting down Connection Pool...");
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            logger.info("Connection Pool terminated successfully.");
        }
    }
}
