package com.ghr.common.error;

/** Thrown when a request is syntactically valid but semantically invalid; mapped to HTTP 400. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
