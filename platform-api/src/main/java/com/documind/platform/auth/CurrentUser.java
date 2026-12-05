package com.documind.platform.auth;

import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/** Identity of the caller, built only from a verified token. */
public record CurrentUser(UUID userId, UUID tenantId, boolean admin) {

    public static CurrentUser from(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        return new CurrentUser(
                UUID.fromString(jwt.getSubject()),
                UUID.fromString(jwt.getClaimAsString("tenant_id")),
                roles != null && roles.contains("ADMIN"));
    }
}
