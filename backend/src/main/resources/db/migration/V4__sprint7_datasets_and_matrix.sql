-- ============================================================================
-- AutoQA Studio — Flyway V4: Sprint 7 Data-Driven Datasets & Cross-Browser Matrix
-- Mirrors: db/scripts/sprint-07/01_datasets_and_matrix.sql
-- ============================================================================

CREATE TABLE test_datasets (
    id              CHAR(36)     NOT NULL,
    tenant_id       CHAR(36)     NOT NULL,
    project_id      CHAR(36)     NOT NULL,
    name            VARCHAR(150) NOT NULL,
    description     TEXT         NULL,
    rows_json       JSON         NOT NULL, -- Array of JSON objects bound via inputKey per iteration
    row_count       INT          NOT NULL DEFAULT 0,
    created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_datasets_project (project_id),
    CONSTRAINT fk_datasets_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_datasets_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE execution_matrix_configs (
    id                CHAR(36)     NOT NULL,
    tenant_id         CHAR(36)     NOT NULL,
    project_id        CHAR(36)     NOT NULL,
    name              VARCHAR(150) NOT NULL,
    browsers_json     JSON         NOT NULL, -- e.g. ["CHROMIUM","FIREFOX","WEBKIT"]
    viewports_json    JSON         NOT NULL, -- e.g. [{"name":"Desktop","width":1440,"height":900}]
    max_concurrency   INT          NOT NULL DEFAULT 4,
    created_at        DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_matrix_project (project_id),
    CONSTRAINT fk_matrix_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_matrix_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
