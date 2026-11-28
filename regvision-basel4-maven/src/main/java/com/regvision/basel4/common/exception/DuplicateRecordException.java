package com.regvision.basel4.common.exception;

public class DuplicateRecordException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final String sqlState;

    public DuplicateRecordException(String message) {
        super(message);
        this.sqlState = null;
    }

    public DuplicateRecordException(String message, Throwable cause) {
        super(message, cause);
        this.sqlState = null;
    }

    public DuplicateRecordException(String message, String sqlState, Throwable cause) {
        super(message, cause);
        this.sqlState = sqlState;
    }

    public String getSqlState() {
        return sqlState;
    }
}
