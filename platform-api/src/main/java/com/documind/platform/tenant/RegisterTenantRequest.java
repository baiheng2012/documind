package com.documind.platform.tenant;

import jakarta.validation.constraints.*;

/** Request body for registering a tenant and its first administrator. */
public record RegisterTenantRequest(
        @NotBlank @Size(max = 100) String tenantName,
        @NotBlank @Email @Size(max = 254) String adminEmail,
        // BCrypt only accepts 72 bytes, so the password is limited to printable ASCII
        @NotNull @Size(min = 12, max = 72) @Pattern(regexp = "^[\\x20-\\x7E]*$") String adminPassword) {
}
