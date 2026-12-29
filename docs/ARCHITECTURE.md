# AutoQA Studio — System Architecture & MySQL Schema

## 1. Overview
**AutoQA Studio** is an enterprise-ready, AI-native QA Automation Studio for testing any SaaS or enterprise web and API application. It combines deterministic **Playwright** browser automation and **HTTP/API** assertions with an **LLM intelligence layer** for natural-language test authoring, DOM-aware self-healing locators, and automated failure root-cause triage.

### Key Capabilities
- **Multi-Tenant Enterprise Workspace**: Projects (with natural-language `global_rules`), Environments (Dev/QA/Staging/Prod), RBAC, AES-256-GCM encrypted secret vaults, and DB-backed `app_settings` with a first-run React setup wizard (zero static `.env` config required for test suites or LLM keys).
- **Compile-Once Action Plan Caching & Data-Driven Datasets**: Natural-language steps + project `global_rules` + live Playwright **Accessibility Tree** snapshots are compiled once into a cached deterministic JSON Action Plan (`cached_action_plan_json`). Repeat runs skip the LLM completely (\$0 LLM cost) and inject dynamic JSON datasets (`input_payload_json`) at runtime via `inputKey` bindings.
- **Hybrid Test Authoring**: Author UI + API tests via Natural Language (AI-generated), Visual Step Builder, or URL Explorer.
- **Deterministic Execution Engine**: Isolated Playwright `BrowserContext` per test case (Chromium, Firefox, WebKit) + REST/GraphQL API runner.
- **Self-Healing Locators**: Automatic Accessibility-Tree & DOM-aware locator recovery when SaaS UIs change, with confidence scoring and human-in-the-loop approval diffs.
- **Real-Time Observability**: Live SSE step streaming, screenshots, Playwright traces, console/network logs, and AI root-cause triage.
- **CI/CD & Scheduling**: Cron-based schedules, webhook triggers (GitHub Actions, Jenkins, GitLab CI), and JUnit/JSON reporting.

---

## 2. High-Level System Architecture

```mermaid
flowchart TB
    subgraph Client["Frontend (React + TypeScript + Vite)"]
        StudioUI["Test Authoring Studio"]
        LiveConsole["Live Execution Console (SSE)"]
        HealingUI["Self-Healing Diff & Approval UI"]
        AnalyticsUI["Quality & Flakiness Dashboard"]
    end

    subgraph Backend["Backend (Java 21 + Spring Boot 3)"]
        API["REST & SSE Controllers (/api/v1)"]
        Auth["Spring Security (JWT + RBAC + Tenant Context)"]
        Orchestrator["Test Run Orchestrator (Virtual Threads)"]
        Vault["AES-256-GCM Secret Vault"]
        
        subgraph Engines["Execution Engines"]
            PW["Playwright UI Runner"]
            ApiRunner["HTTP / API Runner"]
            DomSan["DOM Sanitizer & Artifact Collector"]
        end

        subgraph AI["AI Intelligence Layer"]
            LlmGW["LlmGatewayService (OpenAI / Gemini / Anthropic / Ollama)"]
            Prompts["PromptTemplateRegistry"]
            Healer["Self-Healing Locator Engine"]
            Triage["Failure Triage Analyzer"]
        end
    end

    subgraph Storage["Persistence & Artifacts"]
        MySQL[("MySQL 8.x")]
        Artifacts["Artifact Storage (Screenshots / Traces / Videos)"]
    end

    TargetApp["Target SaaS / Enterprise App (Web + API)"]

    Client -->|"HTTPS / SSE"| API
    API --> Auth
    Auth --> Orchestrator
    Orchestrator --> PW
    Orchestrator --> ApiRunner
    Orchestrator --> Vault
    PW -->|"Headless/Headed Browser"| TargetApp
    ApiRunner -->|"HTTP/REST/GraphQL"| TargetApp
    PW --> DomSan
    DomSan --> Healer
    Healer --> LlmGW
    Triage --> LlmGW
    LlmGW --> Prompts
    Orchestrator --> MySQL
    DomSan --> Artifacts
```

---

## 3. Execution & Self-Healing Sequence Flow

```mermaid
sequenceDiagram
    actor User as QA Engineer / CI Pipeline
    participant API as Spring Boot API
    participant Orch as Run Orchestrator
    participant PW as Playwright Runner
    participant Target as Target SaaS App
    participant LLM as LLM Gateway (Self-Heal)
    participant DB as MySQL 8

    User->>API: POST /api/v1/runs (suiteId, envId, browser)
    API->>DB: Create test_runs (QUEUED)
    API-->>User: 202 Accepted (runId) + SSE stream URL

    Orch->>DB: Update test_runs (RUNNING) & check cached_action_plan_json
    alt Action Plan Cache Miss
        Orch->>PW: Open target URL & capture Accessibility Tree snapshot
        PW->>LLM: NL_TO_TEST_STEPS_V1 (global_rules, steps, inputKeys, ARIA tree)
        LLM-->>DB: Save compiled cached_action_plan_json
    else Action Plan Cache Hit
        Note over Orch,DB: Skip LLM generation (Fast, zero LLM cost)
    end
    Orch->>PW: Launch isolated BrowserContext & inject input_payload_json

    loop For each TestCase & TestStep
        PW->>Target: Execute action (e.g., CLICK locator / FILL inputKey)
        alt Locator found
            Target-->>PW: Action succeeds
            PW->>DB: Save step_execution_logs (PASSED)
            PW-->>User: SSE event: STEP_PASSED
        else Locator timeout & autoHealEnabled
            PW->>PW: Extract Accessibility Tree + sanitized interactive DOM
            PW->>LLM: SELF_HEAL_LOCATOR_V1 (global_rules, intent, oldLocator, ARIA/DOM)
            LLM-->>PW: JSON {newLocator, confidence, reasoning}
            PW->>Target: Retry action with newLocator
            alt Retry succeeds
                PW->>DB: Save locator_healing_events + step (HEALED)
                PW-->>User: SSE event: STEP_HEALED
            else Retry fails
                PW->>PW: Capture screenshot & trace
                PW->>DB: Save step (FAILED)
                PW->>LLM: FAILURE_TRIAGE_V1 (error, logs, screenshot meta)
                LLM-->>DB: Save root-cause triage summary
                PW-->>User: SSE event: STEP_FAILED
            end
        end
    end

    Orch->>DB: Finalize test_runs (PASSED / FAILED / PARTIAL)
    Orch-->>User: SSE event: RUN_COMPLETED
```

---

## 4. Module & Package Structure

### Backend (`backend/src/main/java/com/autoqa/studio/`)
```text
com.autoqa.studio
├── config/           # Security, CORS, Async executors, LLM provider configs
├── common/           # GlobalExceptionHandler, TenantContext, CryptoService (AES-256-GCM), SsrfGuard
├── identity/         # Tenants, Users, JWT Auth, RBAC
├── project/          # Projects, Environments, EncryptedSecrets
├── authoring/        # TestSuites, TestCases, TestSteps, AI NL-to-Steps service
├── execution/        # TestRuns, Orchestrator, SSE RunEventPublisher
│   ├── ui/           # PlaywrightRunner, StepActionHandlers, DomSanitizer
│   └── api/          # ApiStepRunner, JsonPath & Schema assertions
├── healing/          # SelfHealingService, LocatorHealingEvent, Approval workflow
├── ai/               # LlmClient interface, OpenAI/Gemini/Anthropic adapters, PromptTemplateRegistry, FailureTriageService
├── scheduling/       # Cron TestSchedules, CI/CD Webhook triggers
└── reporting/        # Dashboard metrics, Flakiness analytics, JUnit XML exporter
```

### Frontend (`frontend/src/`)
```text
src/
├── api/              # Typed REST & SSE clients
├── types/            # Shared TypeScript interfaces matching backend DTOs
├── components/       # Reusable UI primitives (badges, modals, code/diff viewers)
└── features/
    ├── auth/         # Login, tenant switcher
    ├── projects/     # Project, Environment, & Secret Vault management
    ├── studio/       # AI Natural Language Authoring + Visual Step Editor
    ├── runs/         # Live SSE Execution Console, Screenshot & Trace Inspector
    ├── healing/      # Self-Healing Locator Diff & Approve/Reject Queue
    └── analytics/    # Pass rate, flakiness trends, CI webhook tokens
```

---

## 5. Core REST & SSE API Contract

| Endpoint | Method | Purpose |
|---|---|---|
| `/api/v1/auth/login` | POST | Authenticate user and issue JWT |
| `/api/v1/settings/status` | GET | Check whether LLM & studio settings are configured (drives first-run UI modal) |
| `/api/v1/settings` | GET / PUT | Read or update DB-backed `app_settings` (API keys encrypted at rest) |
| `/api/v1/projects` | GET / POST | List or create projects (including `global_rules`) |
| `/api/v1/projects/{id}/environments` | GET / POST | Manage target app URLs & env vars |
| `/api/v1/projects/{id}/secrets` | GET / POST | Store AES-256-GCM encrypted credentials |
| `/api/v1/projects/{id}/suites` | GET / POST | Manage test suites |
| `/api/v1/suites/{id}/cases` | GET / POST | Manage test cases, `input_payload_json`, & ordered steps |
| `/api/v1/cases/{id}/compile` | POST | Compile/refresh `cached_action_plan_json` using live Accessibility Tree + `global_rules` |
| `/api/v1/ai/generate-steps` | POST | Convert natural language prompt into structured `TestStep`s |
| `/api/v1/ai/explore-url` | POST | Crawl target URL & suggest high-value test cases |
| `/api/v1/runs` | POST | Trigger a suite or single test case execution |
| `/api/v1/runs/{runId}/stream` | GET (SSE) | Stream real-time step/healing/run events |
| `/api/v1/runs/{runId}` | GET | Fetch full run results, artifacts, and AI triage |
| `/api/v1/healing/events` | GET | List pending self-healed locators for review |
| `/api/v1/healing/events/{id}/decision` | POST | Approve (promote to test step) or reject healed locator |
| `/api/v1/webhooks/ci/trigger` | POST | Trigger suite run from GitHub Actions / Jenkins / GitLab |

---

## 6. MySQL 8.x Database Schema

All tables use `ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci` and UUID (`CHAR(36)`) primary keys for safe distributed generation and non-enumerable API IDs.

```sql
-- ============================================================================
-- AutoQA Studio — Core MySQL 8.x Schema (Flyway V1__init_schema.sql)
-- ============================================================================

CREATE TABLE tenants (
    id              CHAR(36)     NOT NULL,
    name            VARCHAR(150) NOT NULL,
    slug            VARCHAR(100) NOT NULL,
    plan_tier       VARCHAR(32)  NOT NULL DEFAULT 'ENTERPRISE',
    created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_tenants_slug (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Dynamic studio-level settings (LLM provider, encrypted API keys, default timeouts) stored in DB instead of static .env files
CREATE TABLE app_settings (
    tenant_id       CHAR(36)     NOT NULL,
    setting_key     VARCHAR(100) NOT NULL,
    setting_value   TEXT         NOT NULL, -- Plaintext for non-sensitive settings, AES-256-GCM ciphertext when is_encrypted = 1
    iv_b64          VARCHAR(64)  NULL,
    is_encrypted    TINYINT(1)   NOT NULL DEFAULT 0,
    updated_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (tenant_id, setting_key),
    CONSTRAINT fk_app_settings_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE users (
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

CREATE TABLE projects (
    id                        CHAR(36)     NOT NULL,
    tenant_id                 CHAR(36)     NOT NULL,
    name                      VARCHAR(150) NOT NULL,
    description               TEXT         NULL,
    global_rules              TEXT         NULL, -- Natural-language QA guardrails injected into LLM generation & self-healing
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

CREATE TABLE environments (
    id              CHAR(36)     NOT NULL,
    project_id      CHAR(36)     NOT NULL,
    name            VARCHAR(80)  NOT NULL, -- DEV, QA, STAGING, PROD
    base_url        VARCHAR(500) NOT NULL,
    api_base_url    VARCHAR(500) NULL,
    variables_json  JSON         NULL,     -- Non-sensitive key/value map
    is_default      TINYINT(1)   NOT NULL DEFAULT 0,
    created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_env_project_name (project_id, name),
    CONSTRAINT fk_env_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE encrypted_secrets (
    id                CHAR(36)     NOT NULL,
    tenant_id         CHAR(36)     NOT NULL,
    project_id        CHAR(36)     NOT NULL,
    environment_id    CHAR(36)     NULL, -- NULL means shared across all project environments
    secret_key        VARCHAR(120) NOT NULL,
    ciphertext_b64    TEXT         NOT NULL, -- AES-256-GCM encrypted payload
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

CREATE TABLE test_suites (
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

CREATE TABLE test_cases (
    id                      CHAR(36)     NOT NULL,
    tenant_id               CHAR(36)     NOT NULL,
    suite_id                CHAR(36)     NOT NULL,
    title                   VARCHAR(255) NOT NULL,
    description             TEXT         NULL,
    natural_lang_prompt     TEXT         NULL, -- Original English prompt / steps if AI-authored
    input_payload_json      JSON         NULL, -- Default data-driven JSON dataset bound via step input_key at runtime
    cached_action_plan_json JSON         NULL, -- Compiled deterministic Playwright Action Plan (zero LLM cost on repeat runs)
    plan_cache_hash         VARCHAR(64)  NULL, -- SHA-256 of natural_lang_prompt + project.global_rules to detect cache invalidation
    test_type               VARCHAR(32)  NOT NULL DEFAULT 'UI', -- UI, API, HYBRID
    priority            VARCHAR(16)  NOT NULL DEFAULT 'MEDIUM', -- P0, P1, MEDIUM, LOW
    status              VARCHAR(24)  NOT NULL DEFAULT 'ACTIVE', -- DRAFT, ACTIVE, QUARANTINED, ARCHIVED
    tags_json           JSON         NULL,
    version             INT          NOT NULL DEFAULT 1,
    created_at          DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at          DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_cases_suite (suite_id),
    KEY idx_cases_tenant (tenant_id),
    CONSTRAINT fk_cases_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_cases_suite FOREIGN KEY (suite_id) REFERENCES test_suites(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE test_steps (
    id                  CHAR(36)     NOT NULL,
    test_case_id        CHAR(36)     NOT NULL,
    step_order          INT          NOT NULL,
    action_type         VARCHAR(48)  NOT NULL, -- NAVIGATE, CLICK, FILL, SELECT, ASSERT_VISIBLE, ASSERT_TEXT, API_REQUEST, ASSERT_JSON_PATH, etc.
    intent_description  VARCHAR(500) NOT NULL, -- Human intent used by AI self-healer
    locator_strategy    VARCHAR(32)  NULL,     -- TEST_ID, ROLE, LABEL, TEXT, CSS, XPATH
    locator_value       VARCHAR(500) NULL,
    input_key           VARCHAR(120) NULL,     -- Optional key referencing input_payload_json for data-driven execution
    input_value         TEXT         NULL,     -- Literal fallback; supports {{env.X}} and {{secret.Y}}
    config_json         JSON         NULL,     -- Extra action config (headers, method, expected status, timeoutMs)
    continue_on_failure TINYINT(1)   NOT NULL DEFAULT 0,
    created_at          DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at          DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_steps_case_order (test_case_id, step_order),
    CONSTRAINT fk_steps_case FOREIGN KEY (test_case_id) REFERENCES test_cases(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE test_runs (
    id              CHAR(36)     NOT NULL,
    tenant_id       CHAR(36)     NOT NULL,
    project_id      CHAR(36)     NOT NULL,
    suite_id        CHAR(36)     NULL,
    environment_id  CHAR(36)     NOT NULL,
    trigger_source  VARCHAR(32)  NOT NULL DEFAULT 'MANUAL', -- MANUAL, SCHEDULE, CI_WEBHOOK
    triggered_by    CHAR(36)     NULL,
    browser         VARCHAR(32)  NOT NULL DEFAULT 'CHROMIUM',
    headless        TINYINT(1)   NOT NULL DEFAULT 1,
    status          VARCHAR(24)  NOT NULL DEFAULT 'QUEUED', -- QUEUED, RUNNING, PASSED, FAILED, PARTIAL, CANCELLED
    total_cases     INT          NOT NULL DEFAULT 0,
    passed_cases    INT          NOT NULL DEFAULT 0,
    failed_cases    INT          NOT NULL DEFAULT 0,
    healed_steps    INT          NOT NULL DEFAULT 0,
    started_at      DATETIME(3)  NULL,
    finished_at     DATETIME(3)  NULL,
    duration_ms     BIGINT       NULL,
    ci_metadata_json JSON        NULL, -- git commit, branch, PR number
    created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_runs_project_created (project_id, created_at DESC),
    KEY idx_runs_tenant_status (tenant_id, status),
    CONSTRAINT fk_runs_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_runs_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_runs_env FOREIGN KEY (environment_id) REFERENCES environments(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE test_run_results (
    id                  CHAR(36)     NOT NULL,
    run_id              CHAR(36)     NOT NULL,
    test_case_id        CHAR(36)     NOT NULL,
    status              VARCHAR(24)  NOT NULL DEFAULT 'QUEUED', -- QUEUED, RUNNING, PASSED, FAILED, SKIPPED
    duration_ms         BIGINT       NULL,
    error_message       TEXT         NULL,
    trace_path          VARCHAR(500) NULL,
    video_path          VARCHAR(500) NULL,
    ai_triage_category  VARCHAR(48)  NULL, -- APP_BUG, LOCATOR_DRIFT, ENV_ISSUE, TEST_DATA, FLAKY_TIMING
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

CREATE TABLE step_execution_logs (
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

CREATE TABLE locator_healing_events (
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
    approval_status     VARCHAR(24)  NOT NULL DEFAULT 'PENDING_REVIEW', -- PENDING_REVIEW, AUTO_PROMOTED, APPROVED, REJECTED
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

CREATE TABLE test_schedules (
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

CREATE TABLE llm_audit_logs (
    id              CHAR(36)     NOT NULL,
    tenant_id       CHAR(36)     NOT NULL,
    prompt_key      VARCHAR(64)  NOT NULL,
    provider        VARCHAR(32)  NOT NULL, -- OPENAI, GEMINI, ANTHROPIC, OLLAMA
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
```

---

## 7. Security & Enterprise Readiness
- **Credential Vault**: All secrets are encrypted with AES-256-GCM using a 256-bit master key from `AUTOQA_MASTER_KEY`. Secret values are injected into Playwright/HTTP steps in memory only and stripped from logs, SSE events, and LLM requests.
- **SSRF Protection**: `SsrfGuard` resolves hostnames before execution and blocks link-local/metadata addresses (`169.254.169.254`, `::1`, RFC1918 unless explicitly allowlisted for private enterprise VPN targets).
- **Zero-Trust Multi-Tenancy**: Every JWT carries `tenantId` and `role`. Repositories enforce `tenantId` predicates on all reads/writes.
