package com.example.boilerplate.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(String code, String field, String message) {

    public static ApiError of(String code, String message) {
        return new ApiError(code, null, message);
    }

    public static ApiError field(String field, String message) {
        return new ApiError("INVALID_FIELD", field, message);
    }
}
