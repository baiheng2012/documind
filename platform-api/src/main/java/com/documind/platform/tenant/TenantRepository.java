package com.documind.platform.tenant;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Data access for tenants. Spring Data generates the implementation. */
public interface TenantRepository extends JpaRepository<Tenant, UUID> {
}
