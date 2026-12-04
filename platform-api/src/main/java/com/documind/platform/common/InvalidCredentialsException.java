package com.documind.platform.common;

/** Thrown when login fails. The message deliberately does not say which part was wrong. */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Invalid email or password");
    }
}
