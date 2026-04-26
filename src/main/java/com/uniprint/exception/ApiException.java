package com.uniprint.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Custom API exception class for handling application errors
 * Maps to the TypeScript ApiError class
 */
@Getter
public class ApiException extends RuntimeException {

    private final int statusCode;
    private final String status;

    public ApiException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
        this.status = String.valueOf(statusCode).startsWith("4") ? "fail" : "error";
    }

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.statusCode = status.value();
        this.status = String.valueOf(statusCode).startsWith("4") ? "fail" : "error";
    }

    // Common factory methods for convenience
    public static ApiException badRequest(String message) {
        return new ApiException(400, message);
    }

    public static ApiException unauthorized(String message) {
        return new ApiException(401, message);
    }

    public static ApiException forbidden(String message) {
        return new ApiException(403, message);
    }

    public static ApiException notFound(String message) {
        return new ApiException(404, message);
    }

    public static ApiException conflict(String message) {
        return new ApiException(409, message);
    }

    public static ApiException internal(String message) {
        return new ApiException(500, message);
    }
}
