# AutoQA Studio — Project Rules & Architecture Guardrails

These rules apply to every file, module, database migration, and prompt in **AutoQA Studio**. All contributors and AI agents MUST adhere to these guardrails.

---

## 1. Product Mission & Scope
AutoQA Studio is an enterprise-grade, AI-assisted QA Automation Studio designed to author, execute, heal, and analyze automated **UI (Playwright)** and **API** tests against any SaaS or enterprise web application (e.g., Salesforce, Workday, SAP, internal React/Angular/Java portals).

Core pillars:
1. **Zero-fragility execution** — deterministic Playwright execution with AI-powered self-healing locators.
2. **Natural-language & visual authoring** — convert plain English requirements or recorded flows into structured, versioned test steps.
3. **Enterprise security** — strict multi-tenant isolation, encrypted target-app credentials, and SSRF protection.
4. **Full observability** — live execution streaming (SSE/WebSocket), screenshots, DOM snapshots, Playwright traces, and AI failure triage.

---

## 2. Approved Tech Stack & Module Boundaries

| Layer | Technology | Rules |
|---|---|---|
| **Backend** | Java 21, Spring Boot 3.x, Maven | Clean layered architecture (`controller` → `service` → `repository` → `engine`). |
| **Database** | MySQL 8.x + Flyway | All schema changes MUST go through versioned Flyway SQL migrations (`V{n}__{desc}.sql`). Never use `spring.jpa.hibernate.ddl-auto=update` or `create`. |
| **UI Test Runner** | Playwright for Java | Run Chromium/Firefox/WebKit in isolated `BrowserContext` per test case. |
| **API Test Runner** | Spring `WebClient` / Java `HttpClient` | Support REST/GraphQL, custom headers, auth injection, JSONPath & schema assertions. |
| **AI / LLM Gateway** | Provider-agnostic `LlmClient` | Support OpenAI, Gemini, Anthropic, and local Ollama via Spring config. Load system prompts from `prompts/02-llm-system-prompts.md` (or classpath `resources/prompts/`). |
| **Frontend** | React 18+, TypeScript (strict), Vite, Tailwind CSS | Component-driven UI, typed API client, real-time execution console via SSE. |

### Repository Layout
```text
autoqa-studio/
├── .antigravity/rules.md
├── .agents/skills/autoqa-builder/SKILL.md
├── docs/ARCHITECTURE.md
├── prompts/
├── backend/          # Spring Boot 3 + Playwright Java + Flyway
└── frontend/         # React + TypeScript + Vite + Tailwind CSS
```

---

## 3. Java & Spring Boot Guardrails

1. **Java 21 Features**: Use `record` classes for all API request/response DTOs, LLM structured outputs, and immutable value objects. Use pattern matching and `switch` expressions where appropriate.
2. **Dependency Injection**: Always use **constructor injection** (no field `@Autowired`).
3. **Entity Isolation**: Never expose JPA `@Entity` classes directly from REST controllers. Always map to/from DTO records.
4. **Transactions**: Keep `@Transactional` boundaries in the `@Service` layer. Never hold a database transaction open while executing a Playwright browser session or calling an external LLM API.
5. **Error Handling**: Use a centralized `@RestControllerAdvice` returning RFC 7807 `ProblemDetail` payloads with stable error codes.
6. **Concurrency**: Run test suites asynchronously on a dedicated bounded `ExecutorService` / virtual-thread executor so HTTP request threads are never blocked.

---

## 4. Playwright & Execution Engine Guardrails

1. **Context Isolation**: Every `TestCase` execution MUST create a fresh `BrowserContext` (clean cookies, localStorage, session) and close it in a `try-with-resources` / `finally` block to prevent memory leaks and zombie browser processes.
2. **Locator Priority Order**: When generating or healing locators, always prefer stability in this strict order:
   1. `data-testid` / `data-test` / `data-qa`
   2. Accessible ARIA role + accessible name (`getByRole`)
   3. Form label / placeholder (`getByLabel`, `getByPlaceholder`)
   4. Stable visible text (`getByText`)
   5. Minimal CSS selector
   6. Relative XPath (last resort; NEVER absolute `/html/body/...` XPath)
3. **Timeouts & Waits**: Never use `Thread.sleep(...)` in test execution. Always use Playwright auto-waiting assertions and configurable per-step timeouts (default: `15_000 ms`).
4. **Compile-Once Action Plan Caching**: Separate natural-language test authoring from deterministic execution. Cache the compiled Playwright JSON Action Plan in `test_cases.cached_action_plan_json` (keyed by a hash of steps + `global_rules`). Repeat runs MUST execute the cached plan deterministically at zero LLM cost; invoke the LLM only on cache miss/invalidation or self-healing fallback.
5. **Data-Driven `inputKey` Binding**: Compiled steps MUST reference dynamic test inputs by `inputKey` (e.g., `"inputKey": "userEmail"`) rather than hardcoding literals. At runtime, the worker injects values from `input_payload_json` (or an execution override dataset) plus `{{env.KEY}}` / `{{secret.KEY}}`.
6. **Artifacts**: Capture screenshot on failure (and optionally every step), console logs, failed network requests, and Playwright trace `.zip` stored under a configurable artifact root (`storage/artifacts/{runId}/`).
7. **Self-Healing Safety**:
   - Trigger AI locator healing ONLY when a locator times out or fails to resolve, and only when `autoHealEnabled = true` on the project/run.
   - Persist every healing event in `locator_healing_events` with `old_locator`, `new_locator`, `confidence_score`, and `status` (`APPLIED_TEMPORARY` vs `APPROVED` vs `REJECTED`).
   - Only auto-promote a healed locator to the canonical test step if `confidence_score >= 0.85` AND project policy allows auto-promotion; otherwise flag for human review.

---

## 5. LLM Integration Guardrails

1. **Structured JSON Only**: Every runtime LLM call MUST request strict JSON matching a defined Java `record` schema. Validate and deserialize with Jackson; retry once with a repair prompt on malformed JSON.
2. **Zero Secret Leakage**: NEVER send raw passwords, bearer tokens, API keys, session cookies, or PII from target apps to any LLM. Mask sensitive DOM input values (`type="password"`, `data-sensitive`, auth headers) before building prompts.
3. **Accessibility Tree First + DOM Trimming**: Prefer Playwright's **Accessibility Tree / ARIA snapshot** as the primary page context sent to the LLM (compact, semantic, maps 1:1 to `getByRole` / `getByLabel`). Only fall back to or supplement with a trimmed interactive DOM snapshot (strip `<script>`, `<style>`, `<svg>` paths, comments, hidden nodes; max ~12 KB HTML).
4. **Project Global Rules Injection**: Always inject `projects.global_rules` (e.g., locator conventions, spinner waits, safety constraints) into generation, exploration, and self-healing prompts.
5. **Auditability**: Log every LLM invocation (prompt key, version, model, token usage, latency, success/failure) to `llm_audit_logs` without storing sensitive payloads.
6. **Resilience**: Wrap LLM calls with timeouts, exponential backoff retries (Resilience4j), and graceful fallback so a provider outage never crashes a test run.

---

## 6. Security & Enterprise Guardrails

1. **Dynamic DB Settings & Secrets Management**:
   - App-level configuration (LLM provider, model, encrypted LLM API keys, default timeouts) is stored in `app_settings` so the studio can be configured from the React onboarding modal (`/api/v1/settings/status`) without editing `.env` files.
   - Both `encrypted_secrets` and sensitive `app_settings` entries MUST be encrypted at rest using **AES-256-GCM** with a master key loaded from environment variables (`AUTOQA_MASTER_KEY`), never hardcoded.
2. **Secret Redaction**: Mask all resolved `{{secret.KEY}}` values in logs, SSE streams, screenshots (where feasible), and API responses.
3. **SSRF Protection**: Validate target URLs before browser navigation or API execution. Block cloud metadata IPs (`169.254.169.254`) and configurable private CIDR blocks unless explicitly allowlisted for internal enterprise testing.
4. **Tenant Isolation**: Every query on tenant-scoped entities (`projects`, `test_suites`, `test_cases`, `test_runs`, `encrypted_secrets`) MUST filter by `tenant_id` derived from the authenticated principal.

---

## 7. Frontend Guardrails

1. **TypeScript Strict Mode**: `"strict": true`, no `any` in API models or component props.
2. **API Layer**: Centralize all REST and SSE calls in `frontend/src/api/`. Never hardcode backend URLs; use `VITE_API_BASE_URL`.
3. **Live UX**: Test run views must stream step-by-step status updates in real time via SSE, with clean reconnect handling and fallback polling.
4. **Design Quality**: Clean, high-contrast developer-studio aesthetic (dark/light theme ready), clear pass/fail/healed status badges, and side-by-side diff views for self-healed locators.

---

## 8. Testing & Definition of Done

A feature is NOT complete until:
- [ ] Flyway migration applies cleanly on a fresh MySQL 8 database.
- [ ] Backend unit tests pass (`mvn test`) and critical repositories/services have integration tests.
- [ ] Frontend type-checks and builds cleanly (`npm run build`).
- [ ] New API endpoints have input validation (`@Valid`) and proper HTTP status codes.
- [ ] No secrets, credentials, or absolute local machine paths are committed.
