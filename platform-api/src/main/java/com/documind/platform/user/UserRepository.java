package com.documind.platform.user;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Data access for users. */
public interface UserRepository extends JpaRepository<AppUser, UUID> {

    /** Returns true if an account already uses this (lower-case) email. */
    boolean existsByEmail(String email);
}
