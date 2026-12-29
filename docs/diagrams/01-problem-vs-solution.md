# AutoQA Studio — QA Problems Solved & Value Architecture

This document visualizes the real-world enterprise QA bottlenecks that **AutoQA Studio** solves and how it consolidates siloed testing tools into one deterministic, AI-assisted platform.

---

## 1. Traditional Enterprise QA Pain Points vs. AutoQA Studio

```mermaid
flowchart LR
    subgraph Problems["Traditional Enterprise QA Bottlenecks"]
        P1["Brittle Locators\nUI changes break 30-50% of suites"]
        P2["Expensive / Slow AI Agents\nCalling LLM on every step & run"]
        P3["Flaky Tests & Timing Races\nHardcoded sleeps & async race failures"]
        P4["Siloed QA Tooling\nSeparate tools for UI, API, Visual, A11y, Perf"]
        P5["Complex Enterprise Auth\nSSO, OAuth2, MFA/TOTP & RBAC overhead"]
        P6["Risky & Inconsistent Runs\nNo guardrails for PROD or custom team standards"]
    end

    subgraph Solutions["AutoQA Studio Solutions"]
        S1["ARIA Tree + DOM Self-Healing\nAuto-recovery + confidence diff queue"]
        S2["Compile-Once Action Plan Cache\nRepeat runs at $0 LLM cost"]
        S3["Auto-Waits + Smart Retry + Quarantine\nAI FLAKY_TIMING triage & flake guard"]
        S4["Unified Multi-Modal Engine\nUI + API + Visual + WCAG + Web Vitals"]
        S5["Auth Profiles + storageState + TOTP\nReusable role sessions & RBAC checks"]
        S6["4-Tier Custom Testing Rules Engine\nAI instructions + deterministic PROD guards"]
    end

    P1 --> S1
    P2 --> S2
    P3 --> S3
    P4 --> S4
    P5 --> S5
    P6 --> S6
```

---

## 2. Why Compile-Once Caching Matters (LLM Cost & Determinism Flow)

```mermaid
flowchart TD
    Start["QA Engineer writes Natural Language Scenario\n+ JSON Input Dataset"] --> Hash["Compute SHA-256 plan_cache_hash\n(scenario + active AI custom rules)"]
    Hash --> Check{"Cached Action Plan\nexists & hash matches?"}

    Check -->|"YES (95%+ of CI & Regression Runs)"| FastPath["Zero-LLM Deterministic Execution\nCost: $0 | Speed: Native Playwright"]
    Check -->|"NO (First Run or Rules Changed)"| CompilePath["Open Target URL in Playwright\nCapture compact Accessibility Tree"]

    CompilePath --> LLM["Call LLM once (NL_TO_TEST_STEPS_V1)\nGenerate structured JSON Action Plan\nwith inputKey bindings"]
    LLM --> SaveCache["Persist cached_action_plan_json\nin MySQL"]
    SaveCache --> FastPath

    FastPath --> Inject["Inject JSON / CSV Dataset via inputKey\n+ env vars + AES-256-GCM secrets"]
    Inject --> Run["Execute Steps Deterministically"]
    Run --> Result{"All Steps Pass?"}
    Result -->|"YES"| Done["PASS — $0 LLM Cost"]
    Result -->|"NO (Locator Timeout)"| Heal["Trigger Self-Healing Fallback ONLY\non broken step (SELF_HEAL_LOCATOR_V1)"]
```

---

## 3. Unified Multi-Modal Testing Coverage (One Studio, 10 Disciplines)

```mermaid
flowchart TB
    Core["AutoQA Studio\nUnified Execution & Rules Core"]

    Core --> UI["1. UI Functional & E2E\nChromium, Firefox, WebKit"]
    Core --> API["2. REST, GraphQL & Contract\nJSONPath, JSON Schema, Chaining"]
    Core --> Hybrid["3. Hybrid UI + API + Mocking\npage.route stubbing & full-stack checks"]
    Core --> Visual["4. Visual Regression\nBaselines, dynamic masking, diff UI"]
    Core --> A11y["5. Accessibility (WCAG 2.1 AA)\naxe-core audits & severity budgets"]
    Core --> Perf["6. Performance & Web Vitals\nLCP, CLS, FCP, TTFB & API SLAs"]
    Core --> Sec["7. Enterprise Auth, RBAC & Security\nstorageState, TOTP MFA, CSP/HSTS headers"]
    Core --> Data["8. Data-Driven & Negative Batch\nJSON/CSV datasets via inputKey"]
    Core --> Matrix["9. Cross-Browser & Responsive Matrix\nDesktop / Tablet / Mobile fan-out"]
    Core --> Explore["10. Exploratory, Smoke & Flake Guard\nAI URL Explorer, Recorder & Quarantine"]
```
