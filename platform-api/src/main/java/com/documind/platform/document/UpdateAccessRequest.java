package com.documind.platform.document;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;

/** New access settings. userIds is only used when visibility is RESTRICTED. */
public record UpdateAccessRequest(
        @NotNull Visibility visibility,
        @Size(max = 100) Set<@NotNull UUID> userIds) {
}
