-- ============================================================================
-- AutoQA Studio — Sprint 2 Standalone MySQL 8.x Schema Script
-- Mirrors: src/main/resources/db/migration/V2__sprint2_custom_testing_rules.sql
-- ============================================================================

USE autoqa_studio;

CREATE TABLE IF NOT EXISTS rule_packs (
    id              CHAR(36)     NOT NULL,
    tenant_id       CHAR(36)     NULL,
    code            VARCHAR(64)  NOT NULL,
    name            VARCHAR(150) NOT NULL,
    description     TEXT         NULL,
    category        VARCHAR(48)  NOT NULL DEFAULT 'GENERAL',
    rules_json      JSON         NOT NULL,
    is_system       TINYINT(1)   NOT NULL DEFAULT 0,
    created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_rule_packs_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS testing_rules (
    id               CHAR(36)     NOT NULL,
    tenant_id        CHAR(36)     NOT NULL,
    scope_level      VARCHAR(24)  NOT NULL, -- WORKSPACE, PROJECT, SUITE, CASE
    scope_id         CHAR(36)     NOT NULL,
    rule_key         VARCHAR(100) NOT NULL,
    name             VARCHAR(180) NOT NULL,
    rule_type        VARCHAR(32)  NOT NULL, -- AI_INSTRUCTION, EXECUTABLE_GUARDRAIL
    instruction_text TEXT         NULL,
    rule_config_json JSON         NULL,
    priority         INT          NOT NULL DEFAULT 100,
    is_enabled       TINYINT(1)   NOT NULL DEFAULT 1,
    created_at       DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at       DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_rules_scope_key (tenant_id, scope_level, scope_id, rule_key),
    KEY idx_rules_tenant_scope (tenant_id, scope_level, scope_id),
    CONSTRAINT fk_rules_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
