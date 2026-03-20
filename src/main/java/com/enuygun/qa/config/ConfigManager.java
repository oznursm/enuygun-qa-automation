package com.enuygun.qa.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Properties;

public final class ConfigManager {

    private static final String CONFIG_PATH = "config/test-config.properties";
    private static final Properties PROPERTIES = loadProperties();

    private ConfigManager() {
    }

    private static Properties loadProperties() {
        Properties properties = new Properties();
        try (InputStream inputStream = ConfigManager.class.getClassLoader().getResourceAsStream(CONFIG_PATH)) {
            if (inputStream == null) {
                throw new IllegalStateException("Configuration file not found on classpath: " + CONFIG_PATH);
            }
            properties.load(inputStream);
            return properties;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to load configuration: " + CONFIG_PATH, exception);
        }
    }

    public static String getString(String key) {
        return getString(key, null);
    }

    public static String getString(String key, String defaultValue) {
        String override = System.getProperty(key);
        if (override != null && !override.isBlank()) {
            return override.trim();
        }

        String value = PROPERTIES.getProperty(key);
        if (value != null && !value.isBlank()) {
            return value.trim();
        }

        if (defaultValue != null) {
            return defaultValue;
        }

        throw new IllegalArgumentException("Missing required configuration value for key: " + key);
    }

    public static int getInt(String key, int defaultValue) {
        return Integer.parseInt(getString(key, String.valueOf(defaultValue)));
    }

    public static boolean getBoolean(String key, boolean defaultValue) {
        return Boolean.parseBoolean(getString(key, String.valueOf(defaultValue)));
    }

    public static Path getPath(String key, String defaultValue) {
        return Path.of(getString(key, defaultValue));
    }

    public static ZoneId getZoneId() {
        return ZoneId.of(getString("timezone", "Europe/Istanbul"));
    }

    public static String require(String key) {
        return Objects.requireNonNull(getString(key), "Missing config value for " + key);
    }
}

