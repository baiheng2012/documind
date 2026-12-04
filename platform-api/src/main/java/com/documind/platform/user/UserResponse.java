package com.documind.platform.user;

import java.util.UUID;

/** Public view of a user; never exposes the password hash. */
public record UserResponse(UUID id, String email, Role role) {

    static UserResponse from(AppUser user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getRole());
    }
}
