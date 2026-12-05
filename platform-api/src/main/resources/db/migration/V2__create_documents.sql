-- Needed as targets of composite foreign keys that keep references inside one tenant
ALTER TABLE users ADD CONSTRAINT uq_users_id_tenant UNIQUE (id, tenant_id);

CREATE TABLE documents (
    id            UUID PRIMARY KEY,
    tenant_id     UUID         NOT NULL REFERENCES tenants (id),
    owner_id      UUID         NOT NULL,
    filename      VARCHAR(255) NOT NULL,
    storage_path  VARCHAR(200) NOT NULL,
    visibility    VARCHAR(20)  NOT NULL CHECK (visibility IN ('TENANT', 'RESTRICTED')),
    status        VARCHAR(20)  NOT NULL CHECK (status IN ('UPLOADED', 'PROCESSING', 'READY', 'FAILED')),
    error_message VARCHAR(500),
    created_at    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_documents_id_tenant UNIQUE (id, tenant_id),
    CONSTRAINT fk_documents_owner FOREIGN KEY (owner_id, tenant_id) REFERENCES users (id, tenant_id)
);

CREATE INDEX idx_documents_tenant_created ON documents (tenant_id, created_at DESC);

CREATE TABLE document_access (
    document_id UUID NOT NULL,
    user_id     UUID NOT NULL,
    tenant_id   UUID NOT NULL,
    PRIMARY KEY (document_id, user_id),
    FOREIGN KEY (document_id, tenant_id) REFERENCES documents (id, tenant_id) ON DELETE CASCADE,
    FOREIGN KEY (user_id, tenant_id) REFERENCES users (id, tenant_id) ON DELETE CASCADE
);

CREATE INDEX idx_document_access_user ON document_access (user_id);
