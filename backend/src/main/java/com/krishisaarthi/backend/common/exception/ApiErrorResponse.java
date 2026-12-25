package com.krishisaarthi.backend.common.exception;

import java.time.Instant;
import java.util.Map;

/**
 * Standard response envelope for API errors.
 *
 * @param timestamp timestamp at which the error was created
 * @param status HTTP status code
 * @param error HTTP reason phrase
 * @param message safe, client-facing error message
 * @param path request path
 * @param fieldErrors validation errors keyed by field or parameter
 */
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
    public ApiErrorResponse {
        fieldErrors = fieldErrors == null ? Map.of() : Map.copyOf(fieldErrors);
    }
}
