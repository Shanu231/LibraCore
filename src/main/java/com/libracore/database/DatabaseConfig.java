package com.libracore.database;

import com.libracore.exception.DatabaseException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.InputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Handles loading, caching, and parsing of application database configuration files.
 * Implemented using the thread-safe Initialization-on-demand holder idiom.
 */
public final class DatabaseConfig {

    private static final Logger logger = LogManager.getLogger(DatabaseConfig.class);
    private final Properties properties = new Properties();
    private final Map<String, String> dotEnvProperties = new HashMap<>();

    private DatabaseConfig() {
        loadDotEnv();
        loadProperties();
    }

    /**
     * Singleton instance provider using class loader thread-safety.
     */
    private static class InstanceHolder {
        private static final DatabaseConfig INSTANCE = new DatabaseConfig();
    }

    /**
     * Obtains the thread-safe singleton instance of the database configuration reader.
     *
     * @return the configuration reader instance.
     */
    public static DatabaseConfig getInstance() {
        return InstanceHolder.INSTANCE;
    }

    private void loadDotEnv() {
        File envFile = new File(".env");
        if (envFile.exists() && envFile.isFile()) {
            logger.info("Found .env file. Loading environment overrides...");
            try (BufferedReader reader = new BufferedReader(new FileReader(envFile))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    int eqIdx = line.indexOf('=');
                    if (eqIdx > 0) {
                        String key = line.substring(0, eqIdx).trim();
                        String val = line.substring(eqIdx + 1).trim();
                        if ((val.startsWith("\"") && val.endsWith("\"")) || (val.startsWith("'") && val.endsWith("'"))) {
                            val = val.substring(1, val.length() - 1);
                        }
                        dotEnvProperties.put(key, val);
                    }
                }
            } catch (IOException e) {
                logger.warn("Failed to read .env file", e);
            }
        }
    }

    private void loadProperties() {
        logger.info("Initializing application configuration parameters from path: {}", DatabaseConstants.PROPERTIES_FILE);
        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream(DatabaseConstants.PROPERTIES_FILE)) {
            if (inputStream == null) {
                logger.error("Configuration file {} was not found on classpath.", DatabaseConstants.PROPERTIES_FILE);
                throw new DatabaseException("Failed to locate database config property file: " + DatabaseConstants.PROPERTIES_FILE);
            }
            properties.load(inputStream);
            logger.info("Configuration properties file loaded successfully.");
        } catch (IOException e) {
            logger.error("IOException encountered while loading property configurations", e);
            throw new DatabaseException("Encountered failure while loading database configuration properties file", e);
        }
    }

    private String resolveValue(String value) {
        if (value == null) {
            return null;
        }
        if (value.startsWith("${") && value.endsWith("}")) {
            String inner = value.substring(2, value.length() - 1);
            int colonIdx = inner.indexOf(':');
            String envVar;
            String defaultValue = "";
            if (colonIdx > 0) {
                envVar = inner.substring(0, colonIdx).trim();
                defaultValue = inner.substring(colonIdx + 1).trim();
            } else {
                envVar = inner.trim();
            }
            String resolved = dotEnvProperties.get(envVar);
            if (resolved == null) {
                resolved = System.getenv(envVar);
            }
            if (resolved != null) {
                return resolved;
            }
            return defaultValue;
        }
        return value;
    }

    /**
     * Gets a configuration value by property enum key.
     *
     * @param property the target configuration property key enum.
     * @return the raw string configuration value.
     */
    public String getProperty(DatabaseProperties property) {
        return resolveValue(properties.getProperty(property.getKey()));
    }

    /**
     * Gets a configuration value by property enum key or falls back to a default value.
     *
     * @param property the target configuration property key enum.
     * @param defaultValue the default fallback string.
     * @return the resolved property string value.
     */
    public String getProperty(DatabaseProperties property, String defaultValue) {
        String value = properties.getProperty(property.getKey());
        return value != null ? resolveValue(value) : resolveValue(defaultValue);
    }

    /**
     * Gets an integer configuration value or returns a default value.
     *
     * @param property the target configuration property key enum.
     * @param defaultValue the default fallback integer value.
     * @return the resolved configuration integer.
     */
    public int getIntProperty(DatabaseProperties property, int defaultValue) {
        String value = getProperty(property);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            logger.warn("Property value: {} for key: {} is not a valid integer. Reverting to default: {}", 
                    value, property.getKey(), defaultValue);
            return defaultValue;
        }
    }

    /**
     * Gets a long integer configuration value or returns a default value.
     *
     * @param property the target configuration property key enum.
     * @param defaultValue the default fallback long value.
     * @return the resolved configuration long integer.
     */
    public long getLongProperty(DatabaseProperties property, long defaultValue) {
        String value = getProperty(property);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            logger.warn("Property value: {} for key: {} is not a valid long. Reverting to default: {}", 
                    value, property.getKey(), defaultValue);
            return defaultValue;
        }
    }
}
