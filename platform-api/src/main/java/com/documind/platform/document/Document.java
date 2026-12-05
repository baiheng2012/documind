package com.documind.platform.document;

import com.documind.platform.auth.CurrentUser;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Metadata of an uploaded file and the rules for who may use it. */
@Entity
@Table(name = "documents")
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 255)
    private String filename;

    @Column(name = "storage_path", nullable = false, updatable = false, length = 200)
    private String storagePath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Visibility visibility;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DocumentStatus status;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @ElementCollection
    @CollectionTable(name = "document_access", joinColumns = @JoinColumn(name = "document_id"))
    private Set<AccessGrant> grants = new HashSet<>();

    /** Required by JPA. */
    protected Document() {
    }

    public Document(UUID tenantId, UUID ownerId, String filename, String storagePath, Visibility visibility) {
        this.tenantId = tenantId;
        this.ownerId = ownerId;
        this.filename = filename;
        this.storagePath = storagePath;
        this.visibility = visibility;
        this.status = DocumentStatus.UPLOADED;
        this.createdAt = Instant.now();
    }

    /** Read rule. Must stay consistent with DocumentRepository.findVisible. */
    public boolean isReadableBy(CurrentUser user) {
        if (!tenantId.equals(user.tenantId())) {
            return false;
        }
        return user.admin()
                || visibility == Visibility.TENANT
                || ownerId.equals(user.userId())
                || grants.stream().anyMatch(g -> g.userId().equals(user.userId()));
    }

    /** Only the owner or an administrator of the same tenant may change a document. */
    public boolean isManageableBy(CurrentUser user) {
        return tenantId.equals(user.tenantId()) && (user.admin() || ownerId.equals(user.userId()));
    }

    /** Replaces the visibility and the list of explicitly allowed users. */
    public void changeAccess(Visibility newVisibility, Collection<UUID> userIds) {
        this.visibility = newVisibility;
        this.grants.clear();
        if (newVisibility == Visibility.RESTRICTED) {
            userIds.forEach(userId -> grants.add(new AccessGrant(userId, tenantId)));
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getFilename() {
        return filename;
    }

    public String getStoragePath() {
        return storagePath;
    }

    public Visibility getVisibility() {
        return visibility;
    }

    public DocumentStatus getStatus() {
        return status;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
