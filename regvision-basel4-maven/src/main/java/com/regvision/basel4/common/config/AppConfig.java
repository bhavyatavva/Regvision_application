package com.regvision.basel4.common.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class AppConfig {
    private static final Properties PROPS = new Properties();

    static {
        try (InputStream is = AppConfig.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (is != null) {
                PROPS.load(is);
            }
        } catch (IOException ignored) {
            // Environment variables still provide configuration if db.properties is absent
        }
    }

    private AppConfig() {
    }

    public static String getDbUrl() {
        String env = System.getenv("DB_URL");
        if (env != null && !env.trim().isEmpty()) {
            return env.trim();
        }
        return PROPS.getProperty("db.url", "jdbc:postgresql://localhost:5432/regvision_basel4");
    }

    public static String getDbUser() {
        String env = System.getenv("DB_USER");
        if (env != null && !env.trim().isEmpty()) {
            return env.trim();
        }
        return PROPS.getProperty("db.user", "postgres");
    }

    public static String getDbPassword() {
        String env = System.getenv("DB_PASSWORD");
        if (env != null) {
            return env;
        }
        return PROPS.getProperty("db.password", "");
    }
}
