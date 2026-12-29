-- ============================================================================
-- AutoQA Studio — Flyway V2: Sprint 2 Custom Testing Rules Engine
-- Mirrors: db/scripts/sprint-02/01_custom_testing_rules.sql
-- ============================================================================

CREATE TABLE rule_packs (
    id              CHAR(36)     NOT NULL,
    tenant_id       CHAR(36)     NULL, -- NULL = system built-in pack available to all tenants
    code            VARCHAR(64)  NOT NULL,
    name            VARCHAR(150) NOT NULL,
    description     TEXT         NULL,
    category        VARCHAR(48)  NOT NULL DEFAULT 'GENERAL', -- GENERAL, PROD_SAFETY, A11Y, PERFORMANCE, SECURITY
    rules_json      JSON         NOT NULL, -- Array of template rules applied when pack is activated
    is_system       TINYINT(1)   NOT NULL DEFAULT 0,
    created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_rule_packs_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE testing_rules (
    id               CHAR(36)     NOT NULL,
    tenant_id        CHAR(36)     NOT NULL,
    scope_level      VARCHAR(24)  NOT NULL, -- WORKSPACE, PROJECT, SUITE, CASE
    scope_id         CHAR(36)     NOT NULL, -- tenant_id, project_id, suite_id, or test_case_id
    rule_key         VARCHAR(100) NOT NULL, -- Logical key so narrower scope cleanly overrides broader scope
    name             VARCHAR(180) NOT NULL,
    rule_type        VARCHAR(32)  NOT NULL, -- AI_INSTRUCTION, EXECUTABLE_GUARDRAIL
    instruction_text TEXT         NULL,     -- Natural-language instruction for AI_INSTRUCTION rules
    rule_config_json JSON         NULL,     -- Structured DSL for EXECUTABLE_GUARDRAIL rules
    priority         INT          NOT NULL DEFAULT 100,
    is_enabled       TINYINT(1)   NOT NULL DEFAULT 1,
    created_at       DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at       DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_rules_scope_key (tenant_id, scope_level, scope_id, rule_key),
    KEY idx_rules_tenant_scope (tenant_id, scope_level, scope_id),
    CONSTRAINT fk_rules_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
