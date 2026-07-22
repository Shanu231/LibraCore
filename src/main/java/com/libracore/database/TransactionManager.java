package com.libracore.database;

import com.libracore.exception.DatabaseException;
import com.libracore.exception.LibraCoreException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Manages database transactions utilizing JDBC connections bound to thread contexts.
 * Supports explicit transaction steps as well as templates for functional execution.
 */
public final class TransactionManager {

    private static final Logger logger = LogManager.getLogger(TransactionManager.class);
    private static final ThreadLocal<Connection> currentConnection = new ThreadLocal<>();
    private static volatile ConnectionProvider connectionProvider;
    private static final Object providerLock = new Object();

    private TransactionManager() {
        // Prevent instantiation
    }

    private static ConnectionProvider getProvider() {
        if (connectionProvider == null) {
            synchronized (providerLock) {
                if (connectionProvider == null) {
                    connectionProvider = ConnectionPool.getInstance();
                }
            }
        }
        return connectionProvider;
    }

    /**
     * Overrides the database connection provider (used to inject mocks during unit testing).
     *
     * @param provider the custom ConnectionProvider.
     */
    public static void setConnectionProvider(ConnectionProvider provider) {
        connectionProvider = provider;
    }

    /**
     * Functional interface representing a unit of work to be executed within a transaction boundary.
     *
     * @param <T> the type of result returned by the transaction.
     */
    @FunctionalInterface
    public interface TransactionCallback<T> {
        /**
         * Executes the code block.
         *
         * @return the result.
         * @throws Exception if an error occurs during execution.
         */
        T execute() throws Exception;
    }

    /**
     * Executes a unit of work inside a transaction, committing on success and rolling back on failure.
     *
     * @param callback the block of execution containing database calls.
     * @param <T> the type of the returned object.
     * @return the result of execution.
     */
    public static <T> T execute(TransactionCallback<T> callback) {
        beginTransaction();
        try {
            T result = callback.execute();
            commit();
            return result;
        } catch (Exception e) {
            rollback();
            if (e instanceof LibraCoreException) {
                throw (LibraCoreException) e;
            }
            throw new DatabaseException("Transaction block execution encountered an error", e);
        } finally {
            close();
        }
    }

    /**
     * Explicitly starts a database transaction by binding a connection with autoCommit=false to the active thread.
     */
    public static void beginTransaction() {
        if (currentConnection.get() != null) {
            logger.error("Attempted to start transaction on thread {}, but one is already active.", 
                    Thread.currentThread().getName());
            throw new DatabaseException("A transaction is already active on this thread context.");
        }
        try {
            Connection connection = getProvider().getConnection();
            connection.setAutoCommit(false);
            currentConnection.set(connection);
            logger.debug("Database transaction started on thread context: {}", Thread.currentThread().getName());
        } catch (SQLException e) {
            logger.error("SQLException occurred while starting database transaction", e);
            throw new DatabaseException("Could not initiate database transaction boundary", e);
        }
    }

    /**
     * Retrieves the database connection bound to the current thread if a transaction is active.
     * Otherwise, returns a new connection from the pool.
     *
     * @return a database connection.
     */
    public static Connection getConnection() {
        Connection connection = currentConnection.get();
        if (connection != null) {
            return connection;
        }
        try {
            return getProvider().getConnection();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to acquire connection from database provider", e);
        }
    }

    /**
     * Checks if a transaction is active on the current thread context.
     *
     * @return true if a transaction connection is bound, false otherwise.
     */
    public static boolean isTransactionActive() {
        return currentConnection.get() != null;
    }

    /**
     * Commits the active transaction and logs the completion.
     */
    public static void commit() {
        Connection connection = currentConnection.get();
        if (connection == null) {
            logger.error("Commit requested, but no active transaction bound to thread: {}", Thread.currentThread().getName());
            throw new DatabaseException("No active transaction found on this thread to commit.");
        }
        try {
            connection.commit();
            logger.debug("Database transaction committed successfully on thread: {}", Thread.currentThread().getName());
        } catch (SQLException e) {
            logger.error("SQLException encountered during transaction commit", e);
            throw new DatabaseException("Failed to commit database transaction", e);
        }
    }

    /**
     * Rolls back database changes made within the current transaction context.
     */
    public static void rollback() {
        Connection connection = currentConnection.get();
        if (connection == null) {
            logger.warn("Rollback requested, but no active transaction bound to thread: {}", Thread.currentThread().getName());
            return;
        }
        try {
            connection.rollback();
            logger.info("Database transaction rolled back successfully on thread: {}", Thread.currentThread().getName());
        } catch (SQLException e) {
            logger.error("SQLException encountered during transaction rollback", e);
            throw new DatabaseException("Failed to rollback database transaction", e);
        }
    }

    /**
     * Closes the transaction connection, resets its auto-commit property to true, and unbinds it from the thread.
     */
    public static void close() {
        Connection connection = currentConnection.get();
        if (connection == null) {
            return;
        }
        try {
            if (!connection.isClosed()) {
                connection.setAutoCommit(true);
                connection.close();
            }
            logger.debug("Database connection closed and unbound from thread: {}", Thread.currentThread().getName());
        } catch (SQLException e) {
            logger.error("Failed to release transaction connection on thread: {}", Thread.currentThread().getName(), e);
            throw new DatabaseException("Failed to close database transaction connection context", e);
        } finally {
            currentConnection.remove();
        }
    }
}
