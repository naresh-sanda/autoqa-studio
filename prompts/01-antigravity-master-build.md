# Master Build Prompt — AutoQA Studio

> Use this prompt with Antigravity to scaffold, implement, and verify **AutoQA Studio** end-to-end.

---

## Objective
Build **AutoQA Studio**, a full-stack, enterprise-grade AI QA Automation Studio capable of testing any SaaS or enterprise web and API application.

Before writing any code, read and strictly follow:
1. `.antigravity/rules.md` (coding, Playwright, LLM, and security guardrails)
2. `.agents/skills/autoqa-builder/SKILL.md` (build workflow, commands, and recipes)
3. `docs/ARCHITECTURE.md` (system design, package structure, API contract, and MySQL 8 schema)
4. `prompts/02-llm-system-prompts.md` (runtime system prompts and JSON schemas for the Java backend)

---

## Phased Build Plan

Execute the build in the following vertical slices. Verify each phase compiles and passes tests before moving to the next.

### Phase 1: Repository, Config & Database Foundation
1. Initialize the Spring Boot 3.x + Java 21 Maven project under `backend/` with dependencies:
   - `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `spring-boot-starter-security`
   - `mysql-connector-j`, `flyway-core`, `flyway-mysql`
   - `com.microsoft.playwright:playwright`
   - `io.jsonwebtoken:jjwt-*` (JWT auth)
   - `io.github.resilience4j:resilience4j-spring-boot3`
   - `spring-boot-starter-test` + Testcontainers (MySQL) for integration tests
2. Add `docker-compose.yml` at the project root for local MySQL 8.x (and optional Mailhog/mock target app).
3. Create Flyway migration `backend/src/main/resources/db/migration/V1__init_schema.sql` using the exact MySQL 8 DDL in `docs/ARCHITECTURE.md`.
4. Add `V2__seed_demo_data.sql` (or a dev-profile `DataSeeder`) with a default tenant, admin user (`admin@autoqa.local`), and a sample demo project + test suite so the studio is immediately usable on first launch.

### Phase 2: Identity, Dynamic Settings, Projects, Environments & Encrypted Secret Vault
1. Implement JWT authentication (`POST /api/v1/auth/login`, `GET /api/v1/auth/me`) with `TenantContext` propagation.
2. Implement `CryptoService` (AES-256-GCM using `AUTOQA_MASTER_KEY` env var) and `SsrfGuard`.
3. Implement DB-backed `app_settings` endpoints (`GET /api/v1/settings/status`, `GET/PUT /api/v1/settings`) so LLM provider, model, encrypted API keys, and default timeouts are configurable from the UI with zero static `.env` edits.
4. Implement full CRUD REST endpoints (with Java `record` DTOs and `@RestControllerAdvice` `ProblemDetail` error handling) for:
   - Projects (`/api/v1/projects`, including natural-language `global_rules`)
   - Environments (`/api/v1/projects/{id}/environments`)
   - Encrypted Secrets (`/api/v1/projects/{id}/secrets` — never return plaintext values in `GET` responses)
   - Test Suites, Test Cases (with `input_payload_json` & `cached_action_plan_json`), and ordered Test Steps

### Phase 3: Playwright UI + API Execution Engine & Live SSE Streaming
1. Build `VariableResolver` supporting runtime `inputKey` binding from `input_payload_json` (plus per-run dataset overrides), `{{env.KEY}}`, and `{{secret.KEY}}` interpolation with automatic secret redaction in logs.
2. Implement compile-once Action Plan caching: check `cached_action_plan_json` + `plan_cache_hash` before running; on cache hit, execute deterministically at zero LLM cost; on cache miss, compile via `AccessibilitySnapshotExtractor` + `NL_TO_TEST_STEPS_V1` and persist to MySQL.
3. Build `PlaywrightRunner` using isolated `BrowserContext` per test case (Chromium/Firefox/WebKit) with modular `StepActionHandler` beans:
   - `NAVIGATE`, `CLICK`, `DOUBLE_CLICK`, `FILL`, `CLEAR`, `SELECT_OPTION`, `PRESS_KEY`, `WAIT_FOR_SELECTOR`, `ASSERT_VISIBLE`, `ASSERT_TEXT`, `ASSERT_URL`, `ASSERT_ELEMENT_COUNT`, `SCREENSHOT`
3. Build `ApiStepRunner` supporting `API_REQUEST` (GET/POST/PUT/PATCH/DELETE, headers, JSON body) and `ASSERT_STATUS`, `ASSERT_JSON_PATH`.
4. Capture failure screenshots, console errors, failed network requests, and Playwright trace `.zip` files under `storage/artifacts/{runId}/`.
5. Implement `TestRunOrchestrator` running asynchronously on virtual threads, persisting `test_runs`, `test_run_results`, and `step_execution_logs`, and streaming real-time events via `GET /api/v1/runs/{runId}/stream` (SSE).

### Phase 4: AI Intelligence Layer & Self-Healing Locators
1. Copy the runtime prompts from `prompts/02-llm-system-prompts.md` into `backend/src/main/resources/prompts/` and build `PromptTemplateRegistry`.
2. Build a provider-agnostic `LlmClient` interface with implementations for OpenAI-compatible APIs (works with OpenAI, Gemini OpenAI-compat, and local Ollama) plus a deterministic `MockLlmClient` for offline dev/testing.
3. Wrap all LLM calls in `LlmGatewayService` with strict JSON deserialization into Java `record`s, one JSON-repair retry, Resilience4j timeouts, and logging to `llm_audit_logs`.
4. Implement:
   - `AccessibilitySnapshotExtractor` (Playwright ARIA/Accessibility Tree capture) + `DomSanitizer` fallback.
   - `POST /api/v1/ai/generate-steps` and `POST /api/v1/cases/{id}/compile` (`NL_TO_TEST_STEPS_V1`, injecting `project.global_rules`, `input_payload_json` keys, and live Accessibility Tree).
   - `SelfHealingService` (`SELF_HEAL_LOCATOR_V1`) hooked into `PlaywrightRunner` on locator timeout, recording `locator_healing_events` and supporting auto-promotion (updating both `test_steps` and `cached_action_plan_json`) or human review (`GET /api/v1/healing/events`, `POST /api/v1/healing/events/{id}/decision`).
   - `FailureTriageService` (`FAILURE_TRIAGE_V1`) populating `ai_triage_category`, `ai_triage_summary`, and `ai_suggested_fix` on failed test cases.
   - `POST /api/v1/ai/explore-url` (`APP_EXPLORER_SUGGEST_V1`) to crawl a target page's Accessibility Tree and suggest test scenarios.

### Phase 5: React + TypeScript Studio Frontend
1. Initialize `frontend/` with Vite + React 18 + TypeScript (strict) + Tailwind CSS + Lucide icons.
2. Build a sleek, modern QA Studio UI with:
   - **First-Run Setup Modal**: Checks `/api/v1/settings/status` on boot; prompts for LLM provider/API key and default timeouts if unconfigured.
   - **Sidebar & Project/Environment Switcher** (with Project Global Rules editor).
   - **Test Authoring Studio**: Natural Language AI prompt bar ("Compile Action Plan with AI"), cached-plan status badge ("Cached • \$0 LLM run" vs "Needs Compile"), JSON Input Dataset editor (`input_payload_json`), drag-reorderable Visual Step Editor, and Secret Vault drawer.
   - **Live Execution Console**: Trigger runs, watch real-time SSE step progression, inspect failure screenshots, console/network errors, and AI Root-Cause Triage cards.
   - **Self-Healing Queue**: Side-by-side diff of `old_locator` vs `new_locator`, confidence score badge, AI reasoning, and one-click Approve / Reject buttons.
   - **Dashboard & Analytics**: Pass/fail trends, healed locator count, flaky test list, and CI/CD webhook snippet generator.

### Phase 6: Scheduling, CI/CD Webhooks & End-to-End Verification
1. Implement cron-based `TestSchedule` runner (`@Scheduled` poller) and `POST /api/v1/webhooks/ci/trigger` + JUnit XML export (`GET /api/v1/runs/{runId}/junit.xml`).
2. Run full verification:
   - `mvn test` in `backend/`
   - `npm run build` in `frontend/`
   - Smoke test executing a real Playwright test case against a live sample page and verifying DB persistence + SSE streaming.
3. Provide a clear summary of how to start the stack locally (`docker compose up -d`, backend, frontend) and the demo login credentials.
