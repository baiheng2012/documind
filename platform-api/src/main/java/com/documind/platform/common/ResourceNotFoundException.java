package com.documind.platform.common;

/** Thrown when a resource does not exist or the caller may not know that it exists. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException() {
        super("Resource not found");
    }
}
