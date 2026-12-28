package com.krishisaarthi.backend.common.api;

import java.time.Instant;

/**
 * Standard response envelope for successful API operations.
 *
 * @param <T> type of the response payload
 */
public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        Instant timestamp
) {

    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(true, message, data, Instant.now());
    }

    public static ApiResponse<Void> success(String message) {
        return new ApiResponse<>(true, message, null, Instant.now());
    }
}
