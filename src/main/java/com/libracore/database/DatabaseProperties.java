package com.libracore.database;

/**
 * Type-safe enumeration of configuration property keys required for database operations.
 */
public enum DatabaseProperties {
    URL(DatabaseConstants.PROP_URL, "Database JDBC connection URL"),
    USERNAME(DatabaseConstants.PROP_USERNAME, "Database user account credential"),
    PASSWORD(DatabaseConstants.PROP_PASSWORD, "Database user password credential"),
    MAX_POOL_SIZE(DatabaseConstants.PROP_MAX_POOL_SIZE, "Maximum size limit of connection pool"),
    MIN_IDLE(DatabaseConstants.PROP_MIN_IDLE, "Minimum count of idle connections maintained"),
    CONNECTION_TIMEOUT(DatabaseConstants.PROP_CONN_TIMEOUT, "Maximum duration to wait for connection acquisition"),
    IDLE_TIMEOUT(DatabaseConstants.PROP_IDLE_TIMEOUT, "Maximum time a connection sits idle before release"),
    MAX_LIFETIME(DatabaseConstants.PROP_MAX_LIFETIME, "Maximum lifetime span of a pooled connection"),
    LEAK_DETECTION_THRESHOLD(DatabaseConstants.PROP_LEAK_DETECTION, "Timeout limit triggers thread leak warning");

    private final String key;
    private final String description;

    DatabaseProperties(String key, String description) {
        this.key = key;
        this.description = description;
    }

    /**
     * Retrieves the string configuration property key.
     *
     * @return the property key.
     */
    public String getKey() {
        return key;
    }

    /**
     * Retrieves the description detail of the property.
     *
     * @return the property description.
     */
    public String getDescription() {
        return description;
    }
}
