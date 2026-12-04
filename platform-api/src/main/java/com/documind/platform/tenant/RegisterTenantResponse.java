package com.documind.platform.tenant;

import java.util.UUID;

/** Identifiers of the newly created tenant and administrator. */
public record RegisterTenantResponse(UUID tenantId, UUID adminUserId) {
}
