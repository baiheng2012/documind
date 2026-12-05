package com.documind.platform.document;

import java.time.Instant;
import java.util.UUID;

/** Public view of a document; the internal storage path is not exposed. */
public record DocumentResponse(UUID id, UUID ownerId, String filename, Visibility visibility,
                               DocumentStatus status, String errorMessage, Instant createdAt) {

    static DocumentResponse from(Document d) {
        return new DocumentResponse(d.getId(), d.getOwnerId(), d.getFilename(), d.getVisibility(),
                d.getStatus(), d.getErrorMessage(), d.getCreatedAt());
    }
}
