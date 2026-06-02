package com.ghr.common.error;

/** Thrown when a requested domain resource does not exist; mapped to HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
