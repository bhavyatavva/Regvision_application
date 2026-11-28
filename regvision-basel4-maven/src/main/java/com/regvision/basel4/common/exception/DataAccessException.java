package com.regvision.basel4.common.exception;

public class DataAccessException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final String sqlState;

    public DataAccessException(String message) {
        super(message);
        this.sqlState = null;
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
        this.sqlState = null;
    }

    public DataAccessException(String message, String sqlState, Throwable cause) {
        super(message, cause);
        this.sqlState = sqlState;
    }

    public String getSqlState() {
        return sqlState;
    }
}
