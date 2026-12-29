-- ============================================================================
-- AutoQA Studio — Sprint 6 Standalone MySQL 8.x Schema Script
-- Mirrors: src/main/resources/db/migration/V3__sprint6_multimodal_qa_tables.sql
-- ============================================================================

USE autoqa_studio;

CREATE TABLE IF NOT EXISTS visual_baselines (
    id                CHAR(36)     NOT NULL,
    tenant_id         CHAR(36)     NOT NULL,
    project_id        CHAR(36)     NOT NULL,
    test_case_id      CHAR(36)     NOT NULL,
    snapshot_key      VARCHAR(150) NOT NULL,
    browser           VARCHAR(32)  NOT NULL DEFAULT 'CHROMIUM',
    viewport          VARCHAR(32)  NOT NULL DEFAULT '1440x900',
    baseline_path     VARCHAR(500) NOT NULL,
    mask_selectors_json JSON       NULL,
    approved_by       CHAR(36)     NULL,
    updated_at        DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_visual_baseline_scope (test_case_id, snapshot_key, browser, viewport),
    CONSTRAINT fk_vb_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_vb_case FOREIGN KEY (test_case_id) REFERENCES test_cases(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS visual_diff_results (
    id                CHAR(36)     NOT NULL,
    run_result_id     CHAR(36)     NOT NULL,
    baseline_id       CHAR(36)     NULL,
    snapshot_key      VARCHAR(150) NOT NULL,
    actual_path       VARCHAR(500) NOT NULL,
    diff_path         VARCHAR(500) NULL,
    diff_percent      DECIMAL(6,3) NOT NULL DEFAULT 0.000,
    threshold_percent DECIMAL(6,3) NOT NULL DEFAULT 0.500,
    passed            TINYINT(1)   NOT NULL DEFAULT 1,
    created_at        DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_vdiff_result (run_result_id),
    CONSTRAINT fk_vdiff_run_result FOREIGN KEY (run_result_id) REFERENCES test_run_results(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS a11y_audit_results (
    id                 CHAR(36)     NOT NULL,
    run_result_id      CHAR(36)     NOT NULL,
    page_url           VARCHAR(500) NOT NULL,
    critical_count     INT          NOT NULL DEFAULT 0,
    serious_count      INT          NOT NULL DEFAULT 0,
    moderate_count     INT          NOT NULL DEFAULT 0,
    violations_json    JSON         NULL,
    passed             TINYINT(1)   NOT NULL DEFAULT 1,
    created_at         DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_a11y_result (run_result_id),
    CONSTRAINT fk_a11y_run_result FOREIGN KEY (run_result_id) REFERENCES test_run_results(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS performance_metrics (
    id                 CHAR(36)     NOT NULL,
    run_result_id      CHAR(36)     NOT NULL,
    page_url           VARCHAR(500) NOT NULL,
    lcp_ms             INT          NULL,
    fcp_ms             INT          NULL,
    ttfb_ms            INT          NULL,
    cls_score          DECIMAL(5,4) NULL,
    passed_sla         TINYINT(1)   NOT NULL DEFAULT 1,
    created_at         DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_perf_result (run_result_id),
    CONSTRAINT fk_perf_run_result FOREIGN KEY (run_result_id) REFERENCES test_run_results(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS auth_profiles (
    id                         CHAR(36)     NOT NULL,
    tenant_id                  CHAR(36)     NOT NULL,
    project_id                 CHAR(36)     NOT NULL,
    environment_id             CHAR(36)     NULL,
    name                       VARCHAR(120) NOT NULL,
    role_label                 VARCHAR(64)  NOT NULL DEFAULT 'STANDARD_USER',
    storage_state_cipher_b64   LONGTEXT     NULL,
    storage_state_iv_b64       VARCHAR(64)  NULL,
    totp_secret_key            VARCHAR(120) NULL,
    expires_at                 DATETIME(3)  NULL,
    updated_at                 DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_auth_profile_name (project_id, name),
    CONSTRAINT fk_auth_profile_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_auth_profile_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
