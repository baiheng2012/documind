package com.documind.platform.user;

import jakarta.validation.constraints.*;

/** Request body for adding a user. The tenant is taken from the token, never from the body. */
public record CreateUserRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotNull @Size(min = 12, max = 72) @Pattern(regexp = "^[\\x20-\\x7E]*$") String password,
        @NotNull Role role) {
}
