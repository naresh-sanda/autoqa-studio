# AutoQA Studio — Custom Testing Rules Engine & Multi-Modal Execution Flows

This document illustrates how the **4-Tier Custom Testing Rules Engine**, **Multi-Modal QA checks**, and **Data-Driven / Cross-Browser Matrix fan-out** work together.

---

## 1. 4-Tier Custom Testing Rules Inheritance & Dual-Mode Evaluation

```mermaid
flowchart TB
    subgraph Hierarchy["4-Tier Rule Inheritance (Lower tier overrides higher tier)"]
        W["Tier 1: Workspace Global Rules\n(Company-wide QA & security policy)"]
        P["Tier 2: Project Rules & Rule Packs\n(e.g., Enterprise SaaS Default, Strict WCAG 2.1)"]
        S["Tier 3: Test Suite Rules\n(e.g., Smoke / Prod-Safe / Payment Suite)"]
        C["Tier 4: Test Case Overrides\n(Case-specific waits or allowlists)"]
        W --> P --> S --> C
    end

    C --> Resolver["RuleResolutionService\nProduces EffectiveRuleSet"]

    Resolver --> ModeA["Mode A: AI Natural-Language Rules\n(AI_INSTRUCTION)"]
    Resolver --> ModeB["Mode B: Deterministic Executable Guardrails\n(EXECUTABLE_GUARDRAIL — $0 LLM Cost)"]

    ModeA --> Prompts["Injected into LLM Prompts:\n- NL_TO_TEST_STEPS_V1\n- SELF_HEAL_LOCATOR_V1\n- APP_EXPLORER_SUGGEST_V1"]
    ModeA --> Hash["Included in plan_cache_hash\n(Rule edits trigger clean recompile)"]

    ModeB --> PreStep["Pre-Step Hooks:\n- PROD destructive-action blocker\n- Custom spinner/loader auto-wait"]
    ModeB --> PostStep["Post-Step Hooks:\n- Zero uncaught JS console errors\n- Zero unexpected HTTP 5xx\n- PII / secret-leak scan"]
    ModeB --> Budgets["Quality & SLA Budgets:\n- LCP <= 2500ms | API <= 500ms\n- Visual Diff <= 0.5%\n- WCAG Critical == 0"]
```

---

## 2. Multi-Modal Full-Stack Test Execution Pipeline

```mermaid
flowchart LR
    Auth["1. Auth Setup\nReuse AuthProfile storageState\nor run Login + GENERATE_TOTP"] --> Seed["2. API Precondition\nAPI_REQUEST creates test data\nExtracts {{vars.recordId}}"]
    Seed --> Mock["3. Optional Network Mock\nMOCK_API_ROUTE stubs edge states"]
    Mock --> UI["4. UI Actions & Assertions\nPlaywright clicks, fills, uploads\n+ Custom Spinner Waits"]
    UI --> Checks["5. Quality Audits"]

    subgraph Audits["Integrated Quality Gates"]
        Vis["Visual Regression\nBaseline diff + dynamic masking"]
        A11y["Accessibility Audit\naxe-core WCAG 2.1 AA scan"]
        Perf["Performance Audit\nCore Web Vitals (LCP, CLS, TTFB)"]
        SecHdr["Security Hygiene\nCSP, HSTS, RBAC 403 checks"]
    end

    Checks --> Vis
    Checks --> A11y
    Checks --> Perf
    Checks --> SecHdr

    Vis --> Teardown["6. API Teardown\nDelete test data via API_REQUEST"]
    A11y --> Teardown
    Perf --> Teardown
    SecHdr --> Teardown
```

---

## 3. Data-Driven Batch & Cross-Browser Matrix Fan-Out

```mermaid
flowchart TD
    Trigger["Suite / Case Run Triggered\n(Manual, Cron Schedule, or CI Webhook)"] --> Plan["Load Compiled cached_action_plan_json\n($0 LLM Cost)"]
    Plan --> Dataset{"Attached JSON/CSV\nDataset Rows?"}

    Dataset -->|"Row 1: Valid Admin"| Matrix1["Cross-Browser & Viewport Matrix"]
    Dataset -->|"Row 2: Boundary Input"| Matrix2["Cross-Browser & Viewport Matrix"]
    Dataset -->|"Row 3: Negative / Invalid"| Matrix3["Cross-Browser & Viewport Matrix"]

    subgraph Pool["Bounded Virtual-Thread Worker Pool"]
        M1["Chromium\nDesktop 1440x900"]
        M2["Firefox\nTablet 768x1024"]
        M3["WebKit\nMobile 390x844"]
    end

    Matrix1 --> M1
    Matrix1 --> M2
    Matrix1 --> M3
    Matrix2 --> M1
    Matrix3 --> M1

    M1 --> Agg["Aggregate test_run_results\nMatrix Pass/Fail Grid + JUnit XML + SSE"]
    M2 --> Agg
    M3 --> Agg
```
