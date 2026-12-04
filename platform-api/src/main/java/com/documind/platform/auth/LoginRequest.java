package com.documind.platform.auth;

import jakarta.validation.constraints.*;

/** Login credentials. */
public record LoginRequest(
        @NotBlank @Size(max = 254) String email,
        @NotNull @Size(max = 72) @Pattern(regexp = "^[\\x20-\\x7E]*$") String password) {
}
