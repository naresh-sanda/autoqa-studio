-- ============================================================================
-- AutoQA Studio — Sprint 1 Standalone MySQL 8.x Schema Script
-- Mirrors: src/main/resources/db/migration/V1__sprint1_init_schema.sql
-- ============================================================================

CREATE DATABASE IF NOT EXISTS autoqa_studio
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE autoqa_studio;

CREATE TABLE IF NOT EXISTS tenants (
    id              CHAR(36)     NOT NULL,
    name            VARCHAR(150) NOT NULL,
    slug            VARCHAR(100) NOT NULL,
    plan_tier       VARCHAR(32)  NOT NULL DEFAULT 'ENTERPRISE',
    created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_tenants_slug (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Dynamic studio-level settings (LLM provider, encrypted API keys, default timeouts)
CREATE TABLE IF NOT EXISTS app_settings (
    tenant_id       CHAR(36)     NOT NULL,
    setting_key     VARCHAR(100) NOT NULL,
    setting_value   TEXT         NOT NULL,
    iv_b64          VARCHAR(64)  NULL,
    is_encrypted    TINYINT(1)   NOT NULL DEFAULT 0,
    updated_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (tenant_id, setting_key),
    CONSTRAINT fk_app_settings_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS users (
    id              CHAR(36)     NOT NULL,
    tenant_id       CHAR(36)     NOT NULL,
    email           VARCHAR(255) NOT NULL,
    full_name       VARCHAR(150) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    role            VARCHAR(32)  NOT NULL DEFAULT 'QA_ENGINEER', -- ADMIN, QA_ENGINEER, VIEWER
    is_active       TINYINT(1)   NOT NULL DEFAULT 1,
    created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email),
    KEY idx_users_tenant (tenant_id),
    CONSTRAINT fk_users_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS projects (
    id                        CHAR(36)     NOT NULL,
    tenant_id                 CHAR(36)     NOT NULL,
    name                      VARCHAR(150) NOT NULL,
    description               TEXT         NULL,
    global_rules              TEXT         NULL,
    app_type                  VARCHAR(32)  NOT NULL DEFAULT 'WEB_SAAS', -- WEB_SAAS, API_ONLY, HYBRID
    auto_heal_enabled         TINYINT(1)   NOT NULL DEFAULT 1,
    auto_promote_threshold    DECIMAL(3,2) NOT NULL DEFAULT 0.90,
    default_browser           VARCHAR(32)  NOT NULL DEFAULT 'CHROMIUM', -- CHROMIUM, FIREFOX, WEBKIT
    default_timeout_ms        INT          NOT NULL DEFAULT 15000,
    created_at                DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at                DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_projects_tenant (tenant_id),
    CONSTRAINT fk_projects_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS environments (
    id              CHAR(36)     NOT NULL,
    project_id      CHAR(36)     NOT NULL,
    name            VARCHAR(80)  NOT NULL,
    base_url        VARCHAR(500) NOT NULL,
    api_base_url    VARCHAR(500) NULL,
    variables_json  JSON         NULL,
    is_default      TINYINT(1)   NOT NULL DEFAULT 0,
    created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_env_project_name (project_id, name),
    CONSTRAINT fk_env_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS encrypted_secrets (
    id                CHAR(36)     NOT NULL,
    tenant_id         CHAR(36)     NOT NULL,
    project_id        CHAR(36)     NOT NULL,
    environment_id    CHAR(36)     NULL,
    secret_key        VARCHAR(120) NOT NULL,
    ciphertext_b64    TEXT         NOT NULL,
    iv_b64            VARCHAR(64)  NOT NULL,
    key_version       INT          NOT NULL DEFAULT 1,
    created_at        DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at        DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_secret_scope_key (project_id, environment_id, secret_key),
    KEY idx_secrets_tenant (tenant_id),
    CONSTRAINT fk_secrets_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_secrets_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_secrets_env FOREIGN KEY (environment_id) REFERENCES environments(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS test_suites (
    id              CHAR(36)     NOT NULL,
    tenant_id       CHAR(36)     NOT NULL,
    project_id      CHAR(36)     NOT NULL,
    name            VARCHAR(180) NOT NULL,
    description     TEXT         NULL,
    tags_json       JSON         NULL,
    created_by      CHAR(36)     NULL,
    created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_suites_project (project_id),
    KEY idx_suites_tenant (tenant_id),
    CONSTRAINT fk_suites_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_suites_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS test_cases (
    id                      CHAR(36)     NOT NULL,
    tenant_id               CHAR(36)     NOT NULL,
    suite_id                CHAR(36)     NOT NULL,
    title                   VARCHAR(255) NOT NULL,
    description             TEXT         NULL,
    natural_lang_prompt     TEXT         NULL,
    input_payload_json      JSON         NULL,
    cached_action_plan_json JSON         NULL,
    plan_cache_hash         VARCHAR(64)  NULL,
    test_type               VARCHAR(32)  NOT NULL DEFAULT 'UI', -- UI, API, HYBRID
    priority                VARCHAR(16)  NOT NULL DEFAULT 'MEDIUM', -- P0, P1, MEDIUM, LOW
    status                  VARCHAR(24)  NOT NULL DEFAULT 'ACTIVE', -- DRAFT, ACTIVE, QUARANTINED, ARCHIVED
    tags_json               JSON         NULL,
    version                 INT          NOT NULL DEFAULT 1,
    created_at              DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at              DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_cases_suite (suite_id),
    KEY idx_cases_tenant (tenant_id),
    CONSTRAINT fk_cases_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_cases_suite FOREIGN KEY (suite_id) REFERENCES test_suites(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS test_steps (
    id                  CHAR(36)     NOT NULL,
    test_case_id        CHAR(36)     NOT NULL,
    step_order          INT          NOT NULL,
    action_type         VARCHAR(48)  NOT NULL,
    intent_description  VARCHAR(500) NOT NULL,
    locator_strategy    VARCHAR(32)  NULL,
    locator_value       VARCHAR(500) NULL,
    input_key           VARCHAR(120) NULL,
    input_value         TEXT         NULL,
    config_json         JSON         NULL,
    continue_on_failure TINYINT(1)   NOT NULL DEFAULT 0,
    created_at          DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at          DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_steps_case_order (test_case_id, step_order),
    CONSTRAINT fk_steps_case FOREIGN KEY (test_case_id) REFERENCES test_cases(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS test_runs (
    id               CHAR(36)     NOT NULL,
    tenant_id        CHAR(36)     NOT NULL,
    project_id       CHAR(36)     NOT NULL,
    suite_id         CHAR(36)     NULL,
    environment_id   CHAR(36)     NOT NULL,
    trigger_source   VARCHAR(32)  NOT NULL DEFAULT 'MANUAL', -- MANUAL, SCHEDULE, CI_WEBHOOK
    triggered_by     CHAR(36)     NULL,
    browser          VARCHAR(32)  NOT NULL DEFAULT 'CHROMIUM',
    headless         TINYINT(1)   NOT NULL DEFAULT 1,
    status           VARCHAR(24)  NOT NULL DEFAULT 'QUEUED', -- QUEUED, RUNNING, PASSED, FAILED, PARTIAL, CANCELLED
    total_cases      INT          NOT NULL DEFAULT 0,
    passed_cases     INT          NOT NULL DEFAULT 0,
    failed_cases     INT          NOT NULL DEFAULT 0,
    healed_steps     INT          NOT NULL DEFAULT 0,
    started_at       DATETIME(3)  NULL,
    finished_at      DATETIME(3)  NULL,
    duration_ms      BIGINT       NULL,
    ci_metadata_json JSON         NULL,
    created_at       DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_runs_project_created (project_id, created_at DESC),
    KEY idx_runs_tenant_status (tenant_id, status),
    CONSTRAINT fk_runs_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_runs_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_runs_env FOREIGN KEY (environment_id) REFERENCES environments(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS test_run_results (
    id                  CHAR(36)     NOT NULL,
    run_id              CHAR(36)     NOT NULL,
    test_case_id        CHAR(36)     NOT NULL,
    status              VARCHAR(24)  NOT NULL DEFAULT 'QUEUED', -- QUEUED, RUNNING, PASSED, FAILED, SKIPPED
    duration_ms         BIGINT       NULL,
    error_message       TEXT         NULL,
    trace_path          VARCHAR(500) NULL,
    video_path          VARCHAR(500) NULL,
    ai_triage_category  VARCHAR(48)  NULL,
    ai_triage_summary   TEXT         NULL,
    ai_suggested_fix    TEXT         NULL,
    started_at          DATETIME(3)  NULL,
    finished_at         DATETIME(3)  NULL,
    PRIMARY KEY (id),
    KEY idx_results_run (run_id),
    KEY idx_results_case (test_case_id),
    CONSTRAINT fk_results_run FOREIGN KEY (run_id) REFERENCES test_runs(id) ON DELETE CASCADE,
    CONSTRAINT fk_results_case FOREIGN KEY (test_case_id) REFERENCES test_cases(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS step_execution_logs (
    id                  CHAR(36)     NOT NULL,
    run_result_id       CHAR(36)     NOT NULL,
    test_step_id        CHAR(36)     NOT NULL,
    step_order          INT          NOT NULL,
    status              VARCHAR(24)  NOT NULL, -- PASSED, HEALED, FAILED, SKIPPED
    duration_ms         BIGINT       NULL,
    effective_locator   VARCHAR(500) NULL,
    screenshot_path     VARCHAR(500) NULL,
    error_message       TEXT         NULL,
    console_errors_json JSON         NULL,
    network_errors_json JSON         NULL,
    executed_at         DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_steplogs_result (run_result_id, step_order),
    CONSTRAINT fk_steplogs_result FOREIGN KEY (run_result_id) REFERENCES test_run_results(id) ON DELETE CASCADE,
    CONSTRAINT fk_steplogs_step FOREIGN KEY (test_step_id) REFERENCES test_steps(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS locator_healing_events (
    id                  CHAR(36)     NOT NULL,
    tenant_id           CHAR(36)     NOT NULL,
    project_id          CHAR(36)     NOT NULL,
    test_step_id        CHAR(36)     NOT NULL,
    run_result_id       CHAR(36)     NOT NULL,
    old_strategy        VARCHAR(32)  NULL,
    old_locator         VARCHAR(500) NOT NULL,
    new_strategy        VARCHAR(32)  NOT NULL,
    new_locator         VARCHAR(500) NOT NULL,
    confidence_score    DECIMAL(4,3) NOT NULL,
    ai_reasoning        TEXT         NOT NULL,
    retry_succeeded     TINYINT(1)   NOT NULL DEFAULT 0,
    approval_status     VARCHAR(24)  NOT NULL DEFAULT 'PENDING_REVIEW',
    reviewed_by         CHAR(36)     NULL,
    reviewed_at         DATETIME(3)  NULL,
    created_at          DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_healing_project_status (project_id, approval_status),
    KEY idx_healing_step (test_step_id),
    CONSTRAINT fk_healing_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_healing_step FOREIGN KEY (test_step_id) REFERENCES test_steps(id) ON DELETE CASCADE,
    CONSTRAINT fk_healing_result FOREIGN KEY (run_result_id) REFERENCES test_run_results(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS test_schedules (
    id              CHAR(36)     NOT NULL,
    tenant_id       CHAR(36)     NOT NULL,
    project_id      CHAR(36)     NOT NULL,
    suite_id        CHAR(36)     NOT NULL,
    environment_id  CHAR(36)     NOT NULL,
    cron_expression VARCHAR(64)  NOT NULL,
    timezone        VARCHAR(64)  NOT NULL DEFAULT 'UTC',
    browser         VARCHAR(32)  NOT NULL DEFAULT 'CHROMIUM',
    is_enabled      TINYINT(1)   NOT NULL DEFAULT 1,
    last_run_at     DATETIME(3)  NULL,
    next_run_at     DATETIME(3)  NULL,
    created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_schedules_enabled_next (is_enabled, next_run_at),
    CONSTRAINT fk_schedules_suite FOREIGN KEY (suite_id) REFERENCES test_suites(id) ON DELETE CASCADE,
    CONSTRAINT fk_schedules_env FOREIGN KEY (environment_id) REFERENCES environments(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS llm_audit_logs (
    id              CHAR(36)     NOT NULL,
    tenant_id       CHAR(36)     NOT NULL,
    prompt_key      VARCHAR(64)  NOT NULL,
    provider        VARCHAR(32)  NOT NULL,
    model_name      VARCHAR(80)  NOT NULL,
    input_tokens    INT          NULL,
    output_tokens   INT          NULL,
    latency_ms      BIGINT       NOT NULL,
    success         TINYINT(1)   NOT NULL DEFAULT 1,
    error_code      VARCHAR(64)  NULL,
    created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_llm_audit_tenant_created (tenant_id, created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
