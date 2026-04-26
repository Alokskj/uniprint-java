package com.uniprint.util;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Standard API response wrapper
 * Maps to the TypeScript ApiResponse class
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {
    private int statusCode;
    private T data;
    private String message;
    private boolean success;

    /**
     * Create a success response
     */
    public static <T> ApiResponse<T> success(int statusCode, T data, String message) {
        return ApiResponse.<T>builder()
                .statusCode(statusCode)
                .data(data)
                .message(message)
                .success(statusCode < 400)
                .build();
    }

    /**
     * Create a success response with default message
     */
    public static <T> ApiResponse<T> success(int statusCode, T data) {
        return success(statusCode, data, "success");
    }

    /**
     * Create a success response with no data
     */
    public static <T> ApiResponse<T> success(int statusCode, String message) {
        return success(statusCode, null, message);
    }
}
