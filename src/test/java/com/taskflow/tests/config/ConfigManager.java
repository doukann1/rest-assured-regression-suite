package com.taskflow.tests.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Central configuration loader reading defaults from config.properties
 * and allowing overrides via JVM system properties (-DbaseUrl=..., -DmaxResponseTimeMs=...).
 */
public final class ConfigManager {

    private static final Properties PROPERTIES = new Properties();

    static {
        try (InputStream is = ConfigManager.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (is != null) {
                PROPERTIES.load(is);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load config.properties", e);
        }
    }

    private ConfigManager() {
    }

    public static String getBaseUrl() {
        return getProperty("baseUrl", "base.url", "");
    }

    public static long getMaxResponseTimeMs() {
        String raw = getProperty("maxResponseTimeMs", "max.response.time.ms", "2000");
        return Long.parseLong(raw.trim());
    }

    public static String getAuthUsername() {
        return getProperty("authUsername", "auth.username", "qa.engineer");
    }

    public static String getAuthPassword() {
        return getProperty("authPassword", "auth.password", "test123");
    }

    private static String getProperty(String sysPropKey, String fileKey, String defaultValue) {
        String sysVal = System.getProperty(sysPropKey);
        if (sysVal != null && !sysVal.isBlank()) {
            return sysVal.trim();
        }
        String fileVal = PROPERTIES.getProperty(fileKey);
        return (fileVal != null && !fileVal.isBlank()) ? fileVal.trim() : defaultValue;
    }
}
