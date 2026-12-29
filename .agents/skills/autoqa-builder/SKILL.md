---
name: autoqa-builder
description: Build, extend, and verify AutoQA Studio — an enterprise AI-powered QA Automation Studio (Java 21/Spring Boot 3, MySQL 8, Playwright Java, React/TypeScript). Use when scaffolding modules, adding test step actions, implementing self-healing locators, writing Flyway migrations, integrating LLM prompts, or running verification suites.
---

# AutoQA Studio Builder Skill

Use this skill whenever you are building, modifying, debugging, or verifying any part of **AutoQA Studio**.

## 1. Mandatory Pre-Flight Reading
Before making changes, inspect these canonical project documents:
1. `.antigravity/rules.md` — non-negotiable coding, security, Playwright, and LLM guardrails.
2. `docs/ARCHITECTURE.md` — system architecture, package structure, execution flows, and the full MySQL 8 schema.
3. `docs/SPRINT_PLAN.md` — active 8-sprint backlog, story IDs (`S1-01`..`S8-06`), and sprint exit gates.
4. `prompts/02-llm-system-prompts.md` — runtime LLM prompt contracts and JSON output schemas for the Java backend.
5. `docs/diagrams/` — visual reference for security boundaries, self-healing state machine, custom rules inheritance, and multi-modal QA pipelines.

---

## 2. Sprint Execution Loop
When asked to build a sprint or story from `docs/SPRINT_PLAN.md`:
1. **Scope the Sprint/Story**: Identify exact story IDs (e.g., `S1-01` through `S1-07`) and confirm all prerequisite Flyway migrations and entities exist.
2. **Build in Vertical Slices**: Follow the DB → Backend → Engine → Controller/SSE → Frontend order below so every story is runnable end-to-end.
3. **Respect Rules & Guardrails**: Verify tenant isolation, AES-256-GCM encryption, SSRF protection, secret redaction, and zero `Thread.sleep` calls.
4. **Verify Against Exit Gate**: Run `mvn test`, `npm run build`, and any sprint-specific smoke checks before marking the sprint complete.

---

## 3. Vertical-Slice Development Workflow
Build features end-to-end in clean vertical slices rather than disconnected stubs:

1. **Database Migration (Flyway)**
   - Create `backend/src/main/resources/db/migration/V{next}__{snake_case_description}.sql`.
   - Follow MySQL 8 conventions (`BIGINT UNSIGNED` or `CHAR(36)` UUIDs per `docs/ARCHITECTURE.md`, `DATETIME(3)`, `utf8mb4_0900_ai_ci`, explicit indexes and foreign keys).
2. **Backend Domain & Persistence**
   - Add/update JPA `@Entity`, Spring Data `JpaRepository`, and DTO `record`s.
   - Always scope queries by `tenantId`.
3. **Service & Engine Layer**
   - Keep business logic in `@Service` classes.
   - Keep Playwright / HTTP execution outside `@Transactional` boundaries.
   - For AI features, call `LlmGatewayService` using a versioned prompt key from `PromptTemplateRegistry` and deserialize into a strongly typed Java `record`.
4. **REST & SSE Controller Layer**
   - Expose RESTful endpoints under `/api/v1/...` with `@Valid` request DTOs.
   - Emit live run events via `RunEventPublisher` (SSE) for any execution state change.
5. **Frontend Integration**
   - Update TypeScript interfaces in `frontend/src/types/`.
   - Add API calls in `frontend/src/api/`.
   - Build or update React components in `frontend/src/features/<domain>/`.
6. **Verify**
   - Run backend build/tests, frontend type-check/build, and smoke-test the changed flow.

---

## 4. Standard Commands

### Backend (`autoqa-studio/backend`)
- Compile & run unit tests:
  ```powershell
  mvn test
  ```
- Package without skipping tests:
  ```powershell
  mvn clean verify
  ```
- Run locally (requires MySQL 8 & env vars):
  ```powershell
  mvn spring-boot:run
  ```
- Install Playwright browsers (first-time setup):
  ```powershell
  mvn exec:java -e -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"
  ```

### Frontend (`autoqa-studio/frontend`)
- Install dependencies:
  ```powershell
  npm install
  ```
- Type-check & production build:
  ```powershell
  npm run build
  ```
- Run dev server:
  ```powershell
  npm run dev
  ```

---

## 5. Common Implementation Recipes

### A. Adding a New UI/API Test Step Action
1. Add the enum constant to `StepActionType` (e.g., `UPLOAD_FILE`, `ASSERT_API_JSON_PATH`, `SWITCH_IFRAME`).
2. Implement a `StepActionHandler` bean annotated with `@Component` so `StepActionRegistry` auto-discovers it.
3. Ensure the handler:
   - Resolves `inputKey` (from `input_payload_json` / runtime dataset), `{{env.KEY}}`, and `{{secret.KEY}}` via `VariableResolver` (never logging resolved secrets).
   - Uses Playwright auto-waits (no `Thread.sleep`).
   - Returns a structured `StepOutcome` (status, durationMs, screenshotPath, errorMessage, healedLocator).
4. Update the `NL_TO_TEST_STEPS_V1` prompt in `prompts/02-llm-system-prompts.md` and `backend/src/main/resources/prompts/` so the AI author knows about the new action.
5. Add the action option and parameter form in the frontend Step Editor.

### B. Adding or Updating an LLM Runtime Prompt
1. Edit the canonical prompt spec in `prompts/02-llm-system-prompts.md` and mirror the template in `backend/src/main/resources/prompts/<prompt_key>.txt`.
2. Bump the version suffix (e.g., `_V1` → `_V2`) if the JSON schema changes.
3. Define or update the matching Java `record` response schema with Jackson annotations.
4. Add a unit test verifying JSON deserialization against sample valid and edge-case LLM outputs.

### C. Implementing Self-Healing Locator Recovery
1. Catch `TimeoutError` / locator-not-found during a UI step.
2. Check `project.isAutoHealEnabled()`.
3. Capture the live page's **Accessibility Tree / ARIA snapshot** via `AccessibilitySnapshotExtractor` (and fallback sanitized DOM via `DomSanitizer.extractInteractiveDom(page)` with sensitive input values masked).
4. Invoke `LlmGatewayService` with `SELF_HEAL_LOCATOR_V1`, passing `project.globalRules`, step intent, failed locator, and the snapshot.
5. Re-attempt the step once with the proposed `newLocator`.
6. Record the result in `locator_healing_events` regardless of whether the retry succeeded or failed. If auto-promoted or approved, update both `test_steps` and `test_cases.cached_action_plan_json`.

### D. Action Plan Compilation & Caching Flow
1. On run trigger (or explicit `POST /api/v1/cases/{id}/compile`), compute `planCacheHash` from `natural_lang_prompt` + resolved AI `testing_rules` (`RuleResolutionService`).
2. If `cached_action_plan_json` exists and `plan_cache_hash` matches, execute deterministically with **zero LLM calls** and inject `input_payload_json` (or CSV/JSON dataset rows) via each step's `inputKey`.
3. On cache miss, open the target URL in Playwright, extract its Accessibility Tree, call `NL_TO_TEST_STEPS_V1`, persist the compiled plan into `cached_action_plan_json` (and sync `test_steps`), then execute.

### E. Adding a Custom Testing Rule (4-Tier Rules Engine)
1. Determine whether the rule is `AI_INSTRUCTION` (injected into LLM prompts and included in `plan_cache_hash`) or `EXECUTABLE_GUARDRAIL` (evaluated deterministically at zero LLM cost).
2. For `EXECUTABLE_GUARDRAIL`, implement a `GuardrailEvaluator` bean registered with `ExecutableRuleEnforcer`:
   - `PRE_STEP`: e.g., `PROD` destructive-action blocker or custom spinner/loader auto-wait.
   - `POST_STEP`: e.g., uncaught JS console error policy, unexpected HTTP 5xx policy, PII/secret-leak scan, or SLA/Web Vitals/WCAG budget check.
3. Ensure `RuleResolutionService` merges rules in `WORKSPACE -> PROJECT -> SUITE -> CASE` order so narrower scopes cleanly override broader defaults.

### F. Adding a Multi-Modal Quality Audit (Visual / WCAG / Web Vitals / Auth)
1. **Visual Regression**: Capture Playwright screenshot with dynamic-region masks, compare against approved `visual_baselines`, store diff image & ratio in `visual_diff_results`, and fail if `diffPercent > ruleBudget`.
2. **Accessibility (WCAG)**: Inject `axe-core` via Playwright `page.addScriptTag`, execute `axe.run()`, persist violations in `a11y_audit_results`, and enforce severity budgets.
3. **Auth Profiles (`storageState` + TOTP)**: Encrypt persisted `storageState` JSON via `CryptoService` in `auth_profiles`, inject into `BrowserContextOptions` on run start, and mask any TOTP codes generated by `GENERATE_TOTP`.

---

## 6. Verification Checklist
Before reporting a task complete:
- [ ] All Flyway migrations are sequential and idempotent.
- [ ] `mvn test` passes with zero errors.
- [ ] `npm run build` succeeds with zero TypeScript errors.
- [ ] No hardcoded API keys, DB passwords, or `Thread.sleep` calls exist in the diff.
- [ ] Every new/changed endpoint respects tenant isolation and secret redaction rules from `.antigravity/rules.md`.
