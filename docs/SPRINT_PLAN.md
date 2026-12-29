# AutoQA Studio — Enterprise Multi-Phase Sprint Plan

This document defines the complete, end-to-end **8-Sprint** delivery roadmap for **AutoQA Studio** — an AI-native, full-spectrum QA Automation Studio engineered to solve real-world SaaS and enterprise testing bottlenecks across UI, API, Visual, Accessibility, Performance, Security/RBAC, and Data-Driven testing.

Every sprint delivers a complete vertical slice (Flyway DB migration → Spring Boot Backend / Engine → React Studio UI → Automated Verification).

---

## 1. Real-World QA Pain Points → AutoQA Studio Solutions

| Real-World QA Problem | AutoQA Studio Solution | Target Sprint |
|---|---|---|
| **Brittle locators & constant SaaS UI churn** | Accessibility Tree + DOM-aware AI Self-Healing (`SELF_HEAL_LOCATOR_V1`), confidence auto-promotion, and human-in-the-loop diff approval queue. | Sprint 5 |
| **High LLM cost & non-deterministic AI runs** | Compile-once `cached_action_plan_json` (`plan_cache_hash`): repeat regression runs execute deterministically at **\$0 LLM cost**. | Sprint 4 |
| **Flaky tests & async timing races** | Playwright auto-waits (zero `Thread.sleep`), custom global spinner-wait rules, smart retry-on-failure, AI `FLAKY_TIMING` classification, and automatic flaky test quarantine. | Sprints 3, 5, 8 |
| **Complex enterprise auth (SSO, OAuth2, MFA/TOTP, RBAC)** | Reusable Auth Setup flows with cached `storageState` per role/env, built-in TOTP/MFA code generation, and multi-role unauthorized-access assertions. | Sprint 6 |
| **Inconsistent QA standards & risky prod runs** | **4-Tier Custom Testing Rules Engine** (Workspace → Project → Suite → Case) supporting both AI natural-language rules and deterministic executable guardrails (prod safety blocks, console/5xx policies, SLA budgets). | Sprints 2, 3 |
| **Hardcoded test data & environment drift** | Data-driven `inputKey` binding against JSON/CSV datasets, environment variables (`{{env.*}}`), and AES-256-GCM Secret Vault (`{{secret.*}}`). | Sprints 2, 3, 7 |
| **Slow test authoring & low regression coverage** | Natural-language AI compilation, Browser Action Recorder, AI URL Explorer, and OpenAPI/Swagger/Postman collection importer. | Sprints 4, 7 |
| **Siloed QA tools (separate tools for UI, API, Visual, A11y, Perf)** | Unified studio supporting UI E2E, REST/GraphQL API + Contract, Visual Regression, WCAG 2.1 Accessibility (`axe-core`), Core Web Vitals/SLA, and Security Header/RBAC checks. | Sprints 3, 6 |
| **"Works on my machine" debugging pain** | Full Playwright `.zip` traces, video recording, step screenshots, console + failed network HAR logs, and AI Root-Cause Triage (`APP_BUG` vs `LOCATOR_DRIFT` vs `ENV_ISSUE`). | Sprints 3, 5 |

---

## 2. Testing Disciplines Covered

1. **UI Functional & E2E Testing** — Chromium, Firefox, WebKit; Shadow DOM, iframes, file upload/download, multi-tab/popup handling, drag-and-drop.
2. **REST, GraphQL & Contract API Testing** — HTTP requests, JSONPath, JSON Schema validation, response-time SLAs, variable chaining (API setup → UI verify → API teardown).
3. **Hybrid UI + API & Network Mocking** — Intercept/stub backend routes (`page.route`) to test edge states (500s, empty states, slow networks) deterministically.
4. **Visual Regression Testing** — Per-viewport baseline snapshots, pixel/perceptual diff thresholds, dynamic-region masking (timestamps/avatars), and side-by-side visual approval UI.
5. **Accessibility (WCAG 2.1 AA) Testing** — Automated `axe-core` audits during UI flows with severity thresholds (`CRITICAL`, `SERIOUS`, `MODERATE`).
6. **Performance & Core Web Vitals Testing** — Capture LCP, CLS, FCP, TTFB, and API p95 latency; fail runs violating custom SLA budgets.
7. **Enterprise Auth, RBAC & Security Hygiene** — Multi-role `storageState` reuse, TOTP/MFA support, role-boundary checks (`403`/redirect), security header assertions (CSP, HSTS), and PII/secret-leak detection in logs.
8. **Data-Driven, Negative & Boundary Testing** — Execute a single compiled plan across JSON/CSV datasets (happy path, boundary, invalid/negative inputs) with per-row reporting.
9. **Cross-Browser & Responsive Matrix Testing** — Parallel execution across Desktop, Tablet, and Mobile viewports and browser engines.
10. **Exploratory, Smoke & Regression Suites** — AI URL crawler suggesting P0/P1/edge-case scenarios, tag-based release gates, and cron/CI triggers.

---

## 3. Custom Testing Rules Engine Architecture

AutoQA Studio provides a **4-Tier Inherited Rules Engine** (`Workspace Global` → `Project` → `Test Suite` → `Test Case`) with two complementary rule modes:

- **Mode A — AI Natural-Language Rules (`global_rules` / `custom_rules`)**: Injected into LLM test compilation, exploration, and self-healing prompts (e.g., *"Prefer `data-testid` then ARIA role"*, *"Always assert toast confirmation after form submit"*).
- **Mode B — Deterministic Executable Guardrail Rules (Zero LLM Cost)**: Evaluated automatically by the execution engine on every step/page:
  - **Custom Wait Rules**: Auto-wait for custom app loaders/spinners (e.g., `.loading-overlay`, `[aria-busy='true']`) before actions/assertions.
  - **Console & Network Policies**: Fail test on uncaught JS errors or HTTP 5xx responses (with regex allowlists for known third-party noise).
  - **Environment Safety Guards**: Block destructive clicks/HTTP verbs (`DELETE`, *"Delete Account"*, *"Charge Card"*) when `environment == PROD`.
  - **Quality & SLA Budgets**: Custom thresholds for `LCP <= 2500ms`, `API <= 500ms`, `visualDiff <= 0.5%`, `a11yCritical == 0`.
  - **Reusable Rule Packs**: Built-in templates (*Enterprise SaaS Default*, *Production Safe Smoke*, *Strict WCAG 2.1 AA*, *FinTech Zero-Error*) plus custom team rule packs.

---

## 4. High-Level Sprint Roadmap

```mermaid
flowchart LR
    S1["Sprint 1\nFoundation, DB & Auth"] --> S2["Sprint 2\nWorkspace, Vault & Custom Rules"]
    S2 --> S3["Sprint 3\nPlaywright + API Engine & Live SSE"]
    S3 --> S4["Sprint 4\nAI Engine, ARIA Tree & Plan Cache"]
    S4 --> S5["Sprint 5\nSelf-Healing & AI Triage"]
    S5 --> S6["Sprint 6\nVisual, A11y, Perf, Auth & Mocking"]
    S6 --> S7["Sprint 7\nRecorder, Imports, Matrix & Datasets"]
    S7 --> S8["Sprint 8\nCI/CD, Schedules, Flake Guard & Hardening"]
```

---

## Sprint 1: Foundation, Database Schema & Security Core

**Goal:** Bootable full-stack monorepo with Flyway MySQL 8 schema, multi-tenant JWT/RBAC auth, AES-256-GCM encryption, SSRF protection, and zero-`.env` DB-backed studio settings.

### Backlog & Deliverables
| ID | Layer | Story / Task |
|---|---|---|
| `S1-01` | DevOps | Create root `docker-compose.yml` (MySQL 8.x) and scaffold `backend/` (Java 21 + Spring Boot 3.x + Maven) and `frontend/` (React 18 + TypeScript strict + Vite + Tailwind CSS). |
| `S1-02` | DB | Create Flyway `V1__init_schema.sql` with all 15 core tables from `docs/ARCHITECTURE.md` (`tenants`, `app_settings`, `users`, `projects`, `environments`, `encrypted_secrets`, `test_suites`, `test_cases`, `test_steps`, `test_runs`, `test_run_results`, `step_execution_logs`, `locator_healing_events`, `test_schedules`, `llm_audit_logs`). |
| `S1-03` | DB | Add dev-profile `DataSeeder` with default tenant, admin user (`admin@autoqa.local`), and sample demo project/suite. |
| `S1-04` | Backend | Implement JWT auth (`POST /api/v1/auth/login`, `GET /api/v1/auth/me`), RBAC (`ADMIN`, `QA_ENGINEER`, `VIEWER`), `TenantContext`, and RFC 7807 `ProblemDetail` global exception handler. |
| `S1-05` | Backend | Implement `CryptoService` (AES-256-GCM via `AUTOQA_MASTER_KEY`) and `SsrfGuard` (blocks `169.254.169.254` and non-allowlisted private CIDRs). |
| `S1-06` | Backend | Implement DB-backed `app_settings` API (`GET /api/v1/settings/status`, `GET/PUT /api/v1/settings`) encrypting sensitive LLM API keys at rest. |
| `S1-07` | Frontend | Build Login page, App Shell (sidebar + top bar), and First-Run Setup Wizard modal triggered when `/api/v1/settings/status` is unconfigured. |

### Exit Gate
- [ ] `docker compose up -d` starts MySQL 8 and Flyway applies `V1__init_schema.sql` cleanly.
- [ ] User logs in via React UI, completes Setup Wizard, and encrypted LLM settings persist in `app_settings`.
- [ ] `mvn test` and `npm run build` pass.

---

## Sprint 2: Workspace, Secrets Vault, Custom Testing Rules Engine & Authoring CRUD

**Goal:** Enable QA teams to configure projects, environments, encrypted secrets, custom testing rules (AI + deterministic guardrails), and structured UI/API test suites.

### Backlog & Deliverables
| ID | Layer | Story / Task |
|---|---|---|
| `S2-01` | DB | Add Flyway `V2__custom_testing_rules.sql` creating `testing_rules` and `rule_packs` tables (supporting 4-tier scope: `WORKSPACE`, `PROJECT`, `SUITE`, `CASE`, rule type `AI_INSTRUCTION` vs `EXECUTABLE_GUARDRAIL`, `rule_config_json`, `is_enabled`, priority). |
| `S2-02` | Backend | Projects CRUD (`/api/v1/projects`), Environments CRUD (`/api/v1/projects/{id}/environments`), and Encrypted Secret Vault (`/api/v1/projects/{id}/secrets` — write-only plaintext, masked reads). |
| `S2-03` | Backend | Custom Testing Rules & Rule Packs API (`/api/v1/rules`, `/api/v1/rule-packs`) with effective-rule inheritance resolver (`RuleResolutionService` merging Workspace → Project → Suite → Case). |
| `S2-04` | Backend | Test Suites, Test Cases (with `natural_lang_prompt`, `input_payload_json`, `tags_json`, `priority`, `status`), and ordered Test Steps CRUD (supporting `input_key`, `locator_strategy`, `locator_value`, `config_json`). |
| `S2-05` | Frontend | Project/Environment Switcher, Secret Vault drawer, and **Custom Rules Studio** (toggle built-in rule packs, author AI natural-language rules, configure deterministic spinner waits, prod safety guards, and console/5xx policies). |
| `S2-06` | Frontend | Test Authoring Studio: Suite/Case explorer, Natural Language editor, JSON Input Dataset editor (`input_payload_json`), and drag-reorderable Visual Step Editor. |

### Exit Gate
- [ ] Effective rule inheritance merges Workspace → Project → Suite → Case cleanly with unit test coverage.
- [ ] Tenant isolation verified across all CRUD endpoints; zero plaintext secrets ever returned or logged.
- [ ] Users can create custom rules, secrets, and multi-step UI/API tests end-to-end in the React UI.

---

## Sprint 3: Deterministic Execution Engine (Playwright UI + API + Rule Guardrails) & Live SSE

**Goal:** Execute UI, API, and Hybrid tests deterministically with isolated browsers, runtime dataset/secret injection, active custom rule guardrails, artifact capture, and live SSE streaming.

### Backlog & Deliverables
| ID | Layer | Story / Task |
|---|---|---|
| `S3-01` | Backend | Build `VariableResolver` supporting runtime `inputKey` binding (`input_payload_json` + per-run overrides), step-output variable chaining (`{{vars.orderId}}`), `{{env.KEY}}`, and `{{secret.KEY}}` with log/SSE redaction. |
| `S3-02` | Backend | Build `PlaywrightRunner` with isolated `BrowserContext` per test case (Chromium/Firefox/WebKit), SSRF validation, and modular `StepActionHandler`s: `NAVIGATE`, `CLICK`, `DOUBLE_CLICK`, `FILL`, `CLEAR`, `SELECT_OPTION`, `PRESS_KEY`, `UPLOAD_FILE`, `SWITCH_IFRAME`, `WAIT_FOR_SELECTOR`, `ASSERT_VISIBLE`, `ASSERT_TEXT`, `ASSERT_URL`, `ASSERT_ELEMENT_COUNT`, `SCREENSHOT`. |
| `S3-03` | Backend | Build `ApiStepRunner` supporting REST & GraphQL (`API_REQUEST`), `ASSERT_STATUS`, `ASSERT_JSON_PATH`, `ASSERT_JSON_SCHEMA`, `ASSERT_RESPONSE_TIME`, and response extraction into `{{vars.*}}`. |
| `S3-04` | Backend | Hook `ExecutableRuleEnforcer` into both runners to enforce active deterministic rules (custom spinner auto-waits, PROD destructive-action blocks, uncaught JS console error / unexpected 5xx failure policies, and SLA thresholds). |
| `S3-05` | Backend | Build Artifact Collector (failure/step screenshots, console errors, failed network logs, Playwright `.zip` trace, optional video) and async `TestRunOrchestrator` (virtual threads) + SSE stream (`GET /api/v1/runs/{runId}/stream`). |
| `S3-06` | Frontend | Build Live Execution Console: Run trigger modal (env, browser, dataset override), real-time SSE step timeline, rule-violation badges, screenshot lightbox, console/network tabs, and trace download. |

### Exit Gate
- [ ] Hybrid test (API creates entity → UI verifies entity → API deletes entity) executes end-to-end and streams live SSE events.
- [ ] Enabling a PROD safety guardrail blocks a destructive step before execution and reports a clear rule violation.
- [ ] Every `BrowserContext` closes cleanly in `finally` blocks with zero leaked processes.

---

## Sprint 4: AI Intelligence Layer, Accessibility Tree & Compile-Once Plan Caching

**Goal:** Deliver the provider-agnostic LLM Gateway, Playwright Accessibility Tree capture, compile-once Action Plan caching (\$0 LLM cost on repeat runs), AI natural-language authoring, URL Explorer, and API Test Generator.

### Backlog & Deliverables
| ID | Layer | Story / Task |
|---|---|---|
| `S4-01` | Backend | Mirror all 5 runtime prompts from `prompts/02-llm-system-prompts.md` into `backend/src/main/resources/prompts/` and implement `PromptTemplateRegistry`. |
| `S4-02` | Backend | Build provider-agnostic `LlmClient` (OpenAI-compatible adapter for OpenAI/Gemini/Ollama + `MockLlmClient`) wrapped by `LlmGatewayService` (strict JSON mode, 1x JSON-repair retry, Resilience4j timeouts/retries, `llm_audit_logs`). |
| `S4-03` | Backend | Build `AccessibilitySnapshotExtractor` (Playwright ARIA tree) + `DomSanitizer` fallback (strips scripts/styles/SVGs, masks sensitive inputs, 12 KB budget). |
| `S4-04` | Backend | Implement Compile-Once Action Plan Caching: compute `plan_cache_hash` (SHA-256 of `natural_lang_prompt` + resolved AI `testing_rules`). Cache hit runs `cached_action_plan_json` at **\$0 LLM cost**; cache miss (or `POST /api/v1/cases/{id}/compile`) captures live Accessibility Tree, calls `NL_TO_TEST_STEPS_V1`, and persists the compiled plan. |
| `S4-05` | Backend | Implement `POST /api/v1/ai/generate-steps`, `POST /api/v1/ai/explore-url` (`APP_EXPLORER_SUGGEST_V1`), and `POST /api/v1/ai/generate-api-tests` (`API_TEST_GENERATOR_V1`). |
| `S4-06` | Frontend | Add AI Authoring UX: "Compile Action Plan with AI" bar, Cache Status badge (`Cached • $0 LLM run` vs `Needs Recompile`), URL Explorer modal (one-click import of suggested cases), and API Test Generator modal. |

### Exit Gate
- [ ] First run compiles and caches `cached_action_plan_json`; second run records **0** LLM calls in `llm_audit_logs`.
- [ ] Updating a project/suite custom AI rule invalidates `plan_cache_hash` automatically.
- [ ] Unit tests validate JSON schema parsing and malformed-JSON repair across all 5 prompts.

---

## Sprint 5: Self-Healing Locators & AI Failure Root-Cause Triage

**Goal:** Eliminate brittle UI maintenance with automated Accessibility-Tree + DOM locator healing, human-in-the-loop diff governance, and AI failure root-cause classification.

### Backlog & Deliverables
| ID | Layer | Story / Task |
|---|---|---|
| `S5-01` | Backend | Build `SelfHealingService` (`SELF_HEAL_LOCATOR_V1`) triggered by `PlaywrightRunner` on locator `TimeoutError` when `project.auto_heal_enabled = true`. Injects resolved custom rules + live ARIA/DOM snapshot and retries once. |
| `S5-02` | Backend | Persist every attempt to `locator_healing_events`. Apply `auto_promote_threshold`: auto-promote high-confidence heals (updating both `test_steps` and `cached_action_plan_json`) or queue as `PENDING_REVIEW`. |
| `S5-03` | Backend | Build Healing Review API (`GET /api/v1/healing/events`, `POST /api/v1/healing/events/{id}/decision`) for `APPROVED` / `REJECTED` decisions and emit `STEP_HEALED` SSE events. |
| `S5-04` | Backend | Build `FailureTriageService` (`FAILURE_TRIAGE_V1`) classifying failed cases into `APP_BUG`, `LOCATOR_DRIFT`, `ENV_ISSUE`, `TEST_DATA`, or `FLAKY_TIMING` with summary and suggested fix. |
| `S5-05` | Frontend | Build Self-Healing Queue UI: filterable list, side-by-side `old_locator` vs `new_locator` diff, confidence score badge, AI reasoning, and Approve/Reject actions. |
| `S5-06` | Frontend | Add AI Root-Cause Triage Cards to Run Details with category pill, evidence summary, and recommended fix. |

### Exit Gate
- [ ] Renaming a target button's `data-testid`/label triggers self-healing, passes as `HEALED`, and appears in the Self-Healing Queue.
- [ ] Approving a healed locator updates the cached action plan so the next run passes directly with **0** LLM calls.
- [ ] Simulated HTTP 500 or JS crash produces an `APP_BUG` triage card citing the exact error.

---

## Sprint 6: Multi-Modal QA — Visual Regression, Accessibility (WCAG), Web Vitals, Auth/RBAC & Network Mocking

**Goal:** Expand beyond functional UI/API checks into a complete enterprise quality platform covering visual diffs, WCAG accessibility, Core Web Vitals, enterprise SSO/MFA/RBAC, and network stubbing.

### Backlog & Deliverables
| ID | Layer | Story / Task |
|---|---|---|
| `S6-01` | DB | Add Flyway `V3__multimodal_qa_tables.sql` creating `visual_baselines`, `visual_diff_results`, `a11y_audit_results`, `performance_metrics`, and `auth_profiles` (encrypted `storageState` + TOTP secret refs). |
| `S6-02` | Backend | **Visual Regression Engine**: `ASSERT_VISUAL_SNAPSHOT` step capturing viewport/element screenshots, masking dynamic selectors, computing pixel-diff %, comparing against approved baseline, and exposing baseline approval endpoints. |
| `S6-03` | Backend | **Accessibility (WCAG 2.1) Engine**: `ASSERT_ACCESSIBILITY` step injecting `axe-core` into Playwright pages, recording violations by impact (`CRITICAL`, `SERIOUS`, `MODERATE`), and enforcing custom a11y rule budgets. |
| `S6-04` | Backend | **Performance & Core Web Vitals**: Collect LCP, CLS, FCP, TTFB, and API latency per run; fail when custom SLA rule budgets are breached. |
| `S6-05` | Backend | **Enterprise Auth/RBAC & Network Mocking**: Reusable `AuthProfile` login setup caching `storageState` per role/env, built-in `GENERATE_TOTP` step for MFA, `MOCK_API_ROUTE` (`page.route`) step for deterministic edge-case testing, and security header checks (`ASSERT_SECURITY_HEADERS`). |
| `S6-06` | Frontend | Add Visual Diff Inspector (side-by-side / slider / highlight overlay + "Approve as New Baseline"), Accessibility Violations table, Web Vitals summary strip, and Auth Profile Manager UI. |

### Exit Gate
- [ ] Visual regression test catches a 1-button CSS shift, displays the diff overlay in React, and passes after approving the new baseline.
- [ ] `axe-core` audit detects an intentional missing `alt`/label violation and enforces custom WCAG thresholds.
- [ ] Role-based `AuthProfile` (`ADMIN` vs `VIEWER`) reuses cached `storageState` without re-logging in on every test case.

---

## Sprint 7: Authoring Accelerators & Scale — Recorder, Importers, Data-Driven Batch & Cross-Browser Matrix

**Goal:** Accelerate test creation from existing specs and manual workflows, and scale execution across datasets, browsers, and viewports.

### Backlog & Deliverables
| ID | Layer | Story / Task |
|---|---|---|
| `S7-01` | DB | Add Flyway `V4__datasets_and_matrix.sql` creating `test_datasets` (named CSV/JSON data tables) and `execution_matrix_configs` (browser × viewport combinations). |
| `S7-02` | Backend | **Browser Action Recorder Bridge**: Endpoint + lightweight Playwright headed recorder session (`POST /api/v1/recorder/start`) capturing user clicks/fills/navigations with ARIA-preferred locators directly into a draft `TestCase`. |
| `S7-03` | Backend | **OpenAPI / Swagger & Postman Importer**: Parse OpenAPI 3.x YAML/JSON or Postman v2.1 collections into ready-to-run API `TestSuite`s with AI-enhanced assertions (`API_TEST_GENERATOR_V1`). |
| `S7-04` | Backend | **Data-Driven Batch Execution**: Execute a single compiled `TestCase` across all rows of an attached JSON/CSV dataset with per-row `test_run_results` and zero LLM re-compilation. |
| `S7-05` | Backend | **Cross-Browser & Responsive Matrix Runner**: Fan out suite runs across configured browser (`CHROMIUM`, `FIREFOX`, `WEBKIT`) × viewport (`Desktop 1440x900`, `Tablet 768x1024`, `Mobile 390x844`) combinations in parallel with bounded concurrency. |
| `S7-06` | Frontend | Build Dataset Manager (CSV upload + inline JSON table editor), Import OpenAPI/Postman wizard, "Record Flow" launcher, and Cross-Browser Matrix selector + matrix pass/fail grid. |

### Exit Gate
- [ ] Importing a sample OpenAPI 3.0 spec generates an executable API test suite in under 15 seconds.
- [ ] A 5-row CSV dataset runs 5 iterations of a compiled UI test at **\$0 LLM cost** with individual row results.
- [ ] Matrix run executes Chromium + Firefox across Desktop and Mobile viewports and displays the matrix grid.

---

## Sprint 8: Scheduling, CI/CD Webhooks, Flaky Auto-Quarantine, Analytics & Production Hardening

**Goal:** Deliver enterprise CI/CD automation, cron scheduling, automated flakiness governance, executive quality analytics, and production deployment hardening.

### Backlog & Deliverables
| ID | Layer | Story / Task |
|---|---|---|
| `S8-01` | Backend | Implement Cron `TestSchedule` CRUD (`/api/v1/projects/{id}/schedules`) and `@Scheduled` poller updating `last_run_at`/`next_run_at` and triggering runs. |
| `S8-02` | Backend | Implement CI/CD Webhook trigger (`POST /api/v1/webhooks/ci/trigger` with scoped project API tokens, git commit/branch/PR metadata, optional synchronous wait-for-result mode), Slack/Teams/Email failure notifications, and JUnit XML export (`GET /api/v1/runs/{runId}/junit.xml`). |
| `S8-03` | Backend | Implement **Smart Retry & Flaky Auto-Quarantine**: configurable `maxRetries` on failure, automatic flake score calculation (pass-after-retry ratio), and optional auto-quarantine of chronically flaky tests so CI pipelines stay green. |
| `S8-04` | Backend | Implement Analytics API (`/api/v1/projects/{id}/analytics`): pass/fail trends, self-healed locator count & maintenance hours saved, top flaky tests, WCAG/Web Vitals trends, and LLM token/cost audit breakdown (`llm_audit_logs`). |
| `S8-05` | Frontend | Build Analytics & Flakiness Dashboard, Schedules Manager (cron builder + pause/resume), Quarantined Tests tab, and CI/CD Integration drawer (copy-paste GitHub Actions, GitLab CI, and Jenkins pipeline snippets). |
| `S8-06` | QA / DevOps | Add Testcontainers MySQL integration suite, Playwright end-to-end smoke suite, scheduled artifact retention/cleanup job, multi-stage `backend/Dockerfile` & `frontend/Dockerfile`, and production `docker-compose.yml`. |

### Exit Gate
- [ ] CI webhook executes a tagged smoke suite, posts a failure summary, and returns valid JUnit XML.
- [ ] Flaky test passing on retry is flagged in Analytics and auto-quarantined when exceeding threshold.
- [ ] `mvn clean verify` and `npm run build` pass with zero errors; production Docker images boot cleanly.

---

## Cross-Cutting Definition of Done (Every Sprint)
- [ ] All schema changes are versioned Flyway migrations (never `ddl-auto=update`).
- [ ] Every endpoint enforces `tenant_id` scoping, `@Valid` DTO validation, and `ProblemDetail` errors.
- [ ] Zero raw secrets, passwords, or PII are logged, streamed over SSE, or sent to any LLM.
- [ ] No `Thread.sleep(...)` anywhere in Playwright execution; all browser contexts closed deterministically.
- [ ] Unit tests, integration tests (where applicable), and frontend TypeScript builds pass before closing any sprint.

---

## Key Risks & Mitigations

| Risk | Mitigation |
|---|---|
| **Playwright browser memory leaks / zombie processes** | Enforce `try-with-resources` around `BrowserContext`, bounded virtual-thread/worker pool concurrency, and hard per-case timeouts. |
| **LLM returning malformed JSON or hallucinated locators** | Strict JSON mode, Jackson `record` validation, 1x repair retry, and grounding in live Playwright Accessibility Tree snapshots. |
| **High LLM cost on large regression suites** | Compile-once `cached_action_plan_json` + `inputKey` data-driven runs ensure repeat suites cost **\$0** in LLM calls unless healing triggers. |
| **Accidental destructive actions against Production** | 4-tier Custom Testing Rules Engine with deterministic `PROD` safety guards blocking destructive clicks/HTTP verbs before execution. |
| **Secret leakage to LLM or logs** | Mask `{{secret.*}}` in `VariableResolver`, redact sensitive inputs in `DomSanitizer`, and encrypt `encrypted_secrets` + `app_settings` via AES-256-GCM. |
| **SSRF against cloud metadata or internal networks** | `SsrfGuard` validates every target URL before navigation/HTTP calls with explicit allowlist support for enterprise VPN targets. |
