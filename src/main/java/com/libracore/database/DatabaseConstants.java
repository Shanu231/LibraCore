package com.libracore.database;

/**
 * Defines constants used for database configuration and connection pool tuning.
 */
public final class DatabaseConstants {

    private DatabaseConstants() {
        // Prevent instantiation
    }

    public static final String PROPERTIES_FILE = "database.properties";

    public static final String PROP_URL = "database.url";
    public static final String PROP_USERNAME = "database.username";
    public static final String PROP_PASSWORD = "database.password";

    public static final String PROP_MAX_POOL_SIZE = "database.pool.size.max";
    public static final String PROP_MIN_IDLE = "database.pool.size.min";
    public static final String PROP_CONN_TIMEOUT = "database.pool.timeout.connection";
    public static final String PROP_IDLE_TIMEOUT = "database.pool.timeout.idle";
    public static final String PROP_MAX_LIFETIME = "database.pool.lifetime.max";
    public static final String PROP_LEAK_DETECTION = "database.pool.leak.detection";

    public static final int DEFAULT_MAX_POOL_SIZE = 10;
    public static final int DEFAULT_MIN_IDLE = 2;
    public static final long DEFAULT_CONN_TIMEOUT_MS = 30000;
    public static final long DEFAULT_IDLE_TIMEOUT_MS = 600000;
    public static final long DEFAULT_MAX_LIFETIME_MS = 1800000;
    public static final long DEFAULT_LEAK_DETECTION_MS = 2000;
}
