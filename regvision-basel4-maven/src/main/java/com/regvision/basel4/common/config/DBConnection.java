package com.regvision.basel4.common.config;

import com.regvision.basel4.common.exception.DataAccessException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DBConnection {
    static {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("PostgreSQL JDBC Driver not found in classpath.", e);
        }
    }

    private DBConnection() {
    }

    public static Connection getConnection() {
        try {
            return DriverManager.getConnection(
                AppConfig.getDbUrl(),
                AppConfig.getDbUser(),
                AppConfig.getDbPassword()
            );
        } catch (SQLException e) {
            throw new DataAccessException("Unable to establish PostgreSQL connection: " + e.getMessage(), e);
        }
    }

    public static void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
                // ignore rollback errors
            }
        }
    }

    public static void restoreAutoCommitQuietly(Connection conn, boolean originalAutoCommit) {
        if (conn != null) {
            try {
                conn.setAutoCommit(originalAutoCommit);
            } catch (SQLException ignored) {
                // ignore restore errors
            }
        }
    }

    public static void closeQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException ignored) {
                // ignore close errors
            }
        }
    }
}
