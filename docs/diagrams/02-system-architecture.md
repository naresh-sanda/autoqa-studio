# AutoQA Studio — System Architecture, Security & Database ER Diagrams

This document contains the high-level system architecture, zero-trust security boundary diagram, and MySQL 8 Entity-Relationship diagram for **AutoQA Studio**.

---

## 1. Full Enterprise System Architecture

```mermaid
flowchart TB
    subgraph Users["Users & External Triggers"]
        QA["QA Engineers / Developers\n(Browser)"]
        CI["CI/CD Pipelines\n(GitHub Actions / Jenkins / GitLab)"]
    end

    subgraph Frontend["Frontend — React 18 + TypeScript + Vite + Tailwind"]
        Wizard["First-Run Setup Wizard\n(/api/v1/settings/status)"]
        Studio["Test Authoring Studio\n(NL + Visual Steps + JSON Datasets)"]
        RulesUI["Custom Testing Rules Studio\n(AI Rules + Guardrail Packs)"]
        LiveUI["Live Execution Console\n(SSE Timeline + Traces + Screenshots)"]
        ReviewUI["Review & Analytics\n(Self-Healing Diffs, Visual Diffs, Flake Dashboard)"]
    end

    subgraph Backend["Backend — Java 21 + Spring Boot 3"]
        Gateway["REST & SSE Controllers (/api/v1)\n+ ProblemDetail Error Handler"]
        SecLayer["Spring Security\n(JWT + RBAC + TenantContext + SsrfGuard)"]
        Vault["AES-256-GCM CryptoService\n(app_settings + encrypted_secrets)"]
        RulesEngine["4-Tier RuleResolutionService\n(Workspace -> Project -> Suite -> Case)"]
        Orch["Async TestRunOrchestrator\n(Java 21 Virtual Threads + Cron Poller)"]

        subgraph Runners["Deterministic Execution Engines"]
            PW["Playwright UI Runner\n(Isolated BrowserContext)"]
            ApiRun["HTTP / GraphQL API Runner"]
            Guard["ExecutableRuleEnforcer\n(Spinner Waits, PROD Guards, SLAs)"]
            Multi["Multi-Modal Modules\n(Visual Diff, axe-core A11y, Web Vitals, TOTP)"]
        end

        subgraph AI["AI Intelligence Layer"]
            LlmGW["LlmGatewayService\n(Strict JSON + Resilience4j + Audit)"]
            Prompts["PromptTemplateRegistry\n(5 Versioned Prompts)"]
            Aria["AccessibilitySnapshotExtractor\n+ DomSanitizer (12KB Masked)"]
            Healer["SelfHealingService"]
            Triage["FailureTriageService"]
        end
    end

    subgraph Data["Persistence & External Services"]
        MySQL[("MySQL 8.x\n(Flyway Managed)")]
        Artifacts["Artifact Storage\n(Screenshots, Videos, Traces, Baselines)"]
        LLMProvider["LLM Providers\n(OpenAI / Gemini / Anthropic / Ollama)"]
        TargetApp["Target SaaS / Enterprise App\n(Web UI + REST/GraphQL APIs)"]
    end

    QA -->|"HTTPS / SSE"| Frontend
    CI -->|"Webhook + API Token"| Gateway
    Frontend -->|"REST / SSE"| Gateway
    Gateway --> SecLayer
    SecLayer --> Orch
    SecLayer --> RulesEngine
    Orch --> Vault
    Orch --> Guard
    Orch --> PW
    Orch --> ApiRun
    PW --> Multi
    PW --> Aria
    Aria --> Healer
    Healer --> LlmGW
    Triage --> LlmGW
    LlmGW --> Prompts
    LlmGW -->|"HTTPS JSON"| LLMProvider
    PW -->|"CDP / WebSocket"| TargetApp
    ApiRun -->|"HTTPS"| TargetApp
    Orch --> MySQL
    LlmGW --> MySQL
    PW --> Artifacts
```

---

## 2. Enterprise Security & Zero-Secret-Leakage Boundary

```mermaid
flowchart LR
    Req["Incoming Request\n(JWT or CI Token)"] --> AuthFilter["JWT / Token Filter\nExtract tenantId + role"]
    AuthFilter --> TenantCtx["TenantContext\n(Mandatory tenant_id DB filter)"]
    TenantCtx --> Action{"Action Type"}

    Action -->|"Save Secret / LLM Key"| Encrypt["CryptoService\nAES-256-GCM + Random IV\n(AUTOQA_MASTER_KEY)"]
    Encrypt --> DB[("MySQL\nCiphertext Only")]

    Action -->|"Execute Test Step"| SSRF["SsrfGuard\nBlock 169.254.169.254 &\nnon-allowlisted private CIDRs"]
    SSRF --> Decrypt["In-Memory Decrypt Only\nResolve {{secret.*}}"]
    Decrypt --> Exec["Playwright / HTTP Client"]

    Exec --> Redact["Secret Redactor & DomSanitizer\nStrip passwords, tokens, cookies"]
    Redact --> SafeLogs["Logs / SSE / MySQL / LLM\n(Zero Plaintext Secrets)"]
```

---

## 3. Core MySQL 8 Entity-Relationship Diagram

```mermaid
erDiagram
    TENANTS ||--o{ USERS : has
    TENANTS ||--o{ APP_SETTINGS : configures
    TENANTS ||--o{ PROJECTS : owns
    TENANTS ||--o{ TESTING_RULES : defines

    PROJECTS ||--o{ ENVIRONMENTS : has
    PROJECTS ||--o{ ENCRYPTED_SECRETS : stores
    PROJECTS ||--o{ TEST_SUITES : contains
    PROJECTS ||--o{ AUTH_PROFILES : defines
    PROJECTS ||--o{ TEST_RUNS : executes

    TEST_SUITES ||--o{ TEST_CASES : groups
    TEST_SUITES ||--o{ TEST_SCHEDULES : schedules
    TEST_CASES ||--o{ TEST_STEPS : defines
    TEST_CASES ||--o{ TEST_DATASETS : binds
    TEST_CASES ||--o{ TEST_RUN_RESULTS : produces

    TEST_RUNS ||--o{ TEST_RUN_RESULTS : contains
    TEST_RUN_RESULTS ||--o{ STEP_EXECUTION_LOGS : records
    TEST_RUN_RESULTS ||--o{ LOCATOR_HEALING_EVENTS : triggers
    TEST_RUN_RESULTS ||--o{ VISUAL_DIFF_RESULTS : captures
    TEST_RUN_RESULTS ||--o{ A11Y_AUDIT_RESULTS : audits
    TEST_RUN_RESULTS ||--o{ PERFORMANCE_METRICS : measures

    TENANTS {
        char36 id PK
        varchar name
        varchar slug UK
        varchar plan_tier
    }
    APP_SETTINGS {
        char36 tenant_id PK
        varchar setting_key PK
        text setting_value
        tinyint is_encrypted
    }
    PROJECTS {
        char36 id PK
        char36 tenant_id FK
        varchar name
        text global_rules
        tinyint auto_heal_enabled
        decimal auto_promote_threshold
    }
    TEST_CASES {
        char36 id PK
        char36 suite_id FK
        varchar title
        text natural_lang_prompt
        json input_payload_json
        json cached_action_plan_json
        varchar plan_cache_hash
    }
    TEST_STEPS {
        char36 id PK
        char36 test_case_id FK
        int step_order
        varchar action_type
        varchar locator_strategy
        varchar locator_value
        varchar input_key
    }
    TEST_RUNS {
        char36 id PK
        char36 project_id FK
        char36 environment_id FK
        varchar status
        int total_cases
        int passed_cases
        int failed_cases
        int healed_steps
    }
    LOCATOR_HEALING_EVENTS {
        char36 id PK
        char36 test_step_id FK
        varchar old_locator
        varchar new_locator
        decimal confidence_score
        varchar approval_status
    }
```
