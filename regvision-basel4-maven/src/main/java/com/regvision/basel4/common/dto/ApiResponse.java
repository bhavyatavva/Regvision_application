package com.regvision.basel4.common.dto;

import java.util.Collections;
import java.util.Map;

public class ApiResponse<T> {
    private boolean ok;
    private String message;
    private T data;
    private Map<String, String> errors;

    public ApiResponse() {
    }

    public ApiResponse(boolean ok, String message, T data, Map<String, String> errors) {
        this.ok = ok;
        this.message = message;
        this.data = data;
        this.errors = errors;
    }

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, null, data, null);
    }

    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(true, message, data, null);
    }

    public static <T> ApiResponse<T> error(String message) {
        return new ApiResponse<>(false, message, null, Collections.emptyMap());
    }

    public static <T> ApiResponse<T> validationError(String message, Map<String, String> errors) {
        return new ApiResponse<>(false, message, null, errors);
    }

    public boolean isOk() {
        return ok;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
