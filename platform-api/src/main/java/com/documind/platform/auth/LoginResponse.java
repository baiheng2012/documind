package com.documind.platform.auth;

/** Issued access token and its lifetime in seconds. */
public record LoginResponse(String accessToken, String tokenType, long expiresIn) {
}
