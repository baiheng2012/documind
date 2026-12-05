package com.documind.platform.document;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.UUID;

/** Explicit read permission for one user on a restricted document. */
@Embeddable
public record AccessGrant(
        @Column(name = "user_id", nullable = false) UUID userId,
        @Column(name = "tenant_id", nullable = false) UUID tenantId) {
}
