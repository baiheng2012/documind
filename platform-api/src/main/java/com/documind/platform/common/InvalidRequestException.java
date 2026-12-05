package com.documind.platform.common;

/** Thrown when a request is well formed but breaks a business rule. */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
