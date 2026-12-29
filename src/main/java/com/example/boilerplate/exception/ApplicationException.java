package com.example.boilerplate.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Base type for expected errors whose message is safe to return to API clients. */
@Getter
public class ApplicationException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApplicationException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
}
