package com.documind.platform.user;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Data access for users. */
public interface UserRepository extends JpaRepository<AppUser, UUID> {

    /** Returns true if an account already uses this (lower-case) email. */
    boolean existsByEmail(String email);

    /** Looks up an account by its (lower-case) email. */
    Optional<AppUser> findByEmail(String email);

    /** Lists the users of one tenant only. */
    List<AppUser> findAllByTenantIdOrderByEmail(UUID tenantId);
}
