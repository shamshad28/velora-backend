-- Velora v1 schema. Every business table carries tenant_id so tenant isolation
-- can be enforced in one place and verified by tests.

CREATE TABLE tenants (
    id          VARCHAR(36)  PRIMARY KEY,
    name        VARCHAR(150) NOT NULL,
    slug        VARCHAR(60)  NOT NULL UNIQUE,
    logo_url    TEXT,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE users (
    id             VARCHAR(36)  PRIMARY KEY,
    tenant_id      VARCHAR(36)  NOT NULL REFERENCES tenants(id),
    email          VARCHAR(255) NOT NULL,
    password_hash  VARCHAR(100) NOT NULL,           -- BCrypt hash, never plain text
    name           VARCHAR(120) NOT NULL,
    role           VARCHAR(20)  NOT NULL DEFAULT 'CLIENT'
                   CHECK (role IN ('TENANT_ADMIN', 'CLIENT')),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, email)
);

CREATE TABLE projects (
    id          VARCHAR(36)  PRIMARY KEY,
    tenant_id   VARCHAR(36)  NOT NULL REFERENCES tenants(id),
    title       VARCHAR(200) NOT NULL,
    description TEXT,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE project_members (
    id          VARCHAR(36) PRIMARY KEY,
    tenant_id   VARCHAR(36) NOT NULL REFERENCES tenants(id),
    project_id  VARCHAR(36) NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    user_id     VARCHAR(36) NOT NULL REFERENCES users(id)    ON DELETE CASCADE,
    UNIQUE (project_id, user_id)
);

CREATE TABLE tasks (
    id          VARCHAR(36)  PRIMARY KEY,
    tenant_id   VARCHAR(36)  NOT NULL REFERENCES tenants(id),
    project_id  VARCHAR(36)  NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    title       VARCHAR(200) NOT NULL,
    status      VARCHAR(20)  NOT NULL DEFAULT 'TODO'
                CHECK (status IN ('TODO', 'IN_PROGRESS', 'DONE')),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE files (
    id           VARCHAR(36)  PRIMARY KEY,
    tenant_id    VARCHAR(36)  NOT NULL REFERENCES tenants(id),
    project_id   VARCHAR(36)  NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    uploaded_by  VARCHAR(36)  NOT NULL REFERENCES users(id),
    name         VARCHAR(255) NOT NULL,
    storage_key  TEXT         NOT NULL,
    size_bytes   BIGINT       NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE comments (
    id          VARCHAR(36) PRIMARY KEY,
    tenant_id   VARCHAR(36) NOT NULL REFERENCES tenants(id),
    project_id  VARCHAR(36) NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    author_id   VARCHAR(36) NOT NULL REFERENCES users(id),
    body        TEXT        NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE invitations (
    id          VARCHAR(36)  PRIMARY KEY,
    tenant_id   VARCHAR(36)  NOT NULL REFERENCES tenants(id),
    project_id  VARCHAR(36)  REFERENCES projects(id) ON DELETE CASCADE,
    email       VARCHAR(255) NOT NULL,
    token       VARCHAR(100) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ  NOT NULL,
    accepted_at TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_users_tenant      ON users(tenant_id);
CREATE INDEX idx_projects_tenant   ON projects(tenant_id);
CREATE INDEX idx_members_user      ON project_members(user_id);
CREATE INDEX idx_tasks_project     ON tasks(project_id);
CREATE INDEX idx_files_project     ON files(project_id);
CREATE INDEX idx_comments_project  ON comments(project_id);
