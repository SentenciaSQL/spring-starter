package com.example.boilerplate.common.api;

import java.time.Instant;
import java.util.List;

/** Standard envelope for failed API responses. */
public record ApiErrorResponse(boolean success, String message, List<ApiError> errors, Instant timestamp) {

    public static ApiErrorResponse of(String message, List<ApiError> errors) {
        return new ApiErrorResponse(false, message, List.copyOf(errors), Instant.now());
    }

    public static ApiErrorResponse of(String message, String code) {
        return of(message, List.of(ApiError.of(code, message)));
    }
}
