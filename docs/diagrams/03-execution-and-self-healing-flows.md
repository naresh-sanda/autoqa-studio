# AutoQA Studio — Execution, Self-Healing & Live SSE Flows

This document details the runtime orchestration, compile-once caching, self-healing locator state machine, and real-time Server-Sent Events (SSE) streaming flows.

---

## 1. End-to-End Compilation, Execution & Self-Healing Sequence

```mermaid
sequenceDiagram
    actor User as QA Engineer / CI Pipeline
    participant API as Spring Boot REST / SSE
    participant Rules as RuleResolutionService
    participant Orch as TestRunOrchestrator
    participant PW as Playwright / API Runner
    participant Target as Target SaaS App
    participant LLM as LlmGatewayService
    participant DB as MySQL 8

    User->>API: POST /api/v1/runs (suiteId, envId, browser, datasetOverride)
    API->>DB: Insert test_runs (QUEUED)
    API-->>User: 202 Accepted { runId, streamUrl }
    User->>API: GET /api/v1/runs/{runId}/stream (SSE subscribe)

    Orch->>Rules: Resolve 4-tier rules (Workspace -> Project -> Suite -> Case)
    Orch->>DB: Check cached_action_plan_json & plan_cache_hash

    alt Action Plan Cache Miss
        Orch->>PW: Open target URL & extract Accessibility Tree
        PW->>LLM: NL_TO_TEST_STEPS_V1 (AI rules + scenario + inputKeys + ARIA tree)
        LLM-->>DB: Save cached_action_plan_json & log llm_audit_logs
    else Action Plan Cache Hit
        Note over Orch,DB: Skip LLM completely ($0 LLM cost)
    end

    Orch->>PW: Create isolated BrowserContext (+ optional AuthProfile storageState)

    loop For each step in Action Plan
        PW->>PW: ExecutableRuleEnforcer pre-check (PROD safety guard + spinner wait)
        PW->>Target: Execute action (bound inputKey + env + secret)
        alt Step succeeds
            PW->>PW: ExecutableRuleEnforcer post-check (console/5xx/SLA budget)
            PW->>DB: Save step_execution_logs (PASSED)
            PW-->>User: SSE: STEP_PASSED
        else Locator timeout & autoHealEnabled
            PW->>PW: Extract live ARIA Tree + sanitized DOM (secrets masked)
            PW->>LLM: SELF_HEAL_LOCATOR_V1 (rules + intent + oldLocator + snapshot)
            LLM-->>PW: { found, newStrategy, newLocator, confidenceScore, reasoning }
            PW->>Target: Retry step once with newLocator
            alt Retry succeeds
                PW->>DB: Save locator_healing_events & step_execution_logs (HEALED)
                PW-->>User: SSE: STEP_HEALED
            else Retry fails
                PW->>PW: Capture screenshot, console/network errors & trace.zip
                PW->>DB: Save step_execution_logs (FAILED)
                PW->>LLM: FAILURE_TRIAGE_V1 (error + console + network logs)
                LLM-->>DB: Save ai_triage_category, summary & suggestedFix
                PW-->>User: SSE: STEP_FAILED
            end
        end
    end

    Orch->>PW: Close BrowserContext in finally block
    Orch->>DB: Finalize test_runs (PASSED / FAILED / PARTIAL)
    Orch-->>User: SSE: RUN_COMPLETED
```

---

## 2. Self-Healing Locator Lifecycle & Governance State Machine

```mermaid
stateDiagram-v2
    [*] --> ExecutingStep
    ExecutingStep --> StepPassed : Locator resolved
    ExecutingStep --> LocatorTimedOut : TimeoutError

    LocatorTimedOut --> StepFailed : autoHealEnabled = false
    LocatorTimedOut --> ExtractingContext : autoHealEnabled = true

    ExtractingContext --> CallingLLM : ARIA Tree + Sanitized DOM ready
    CallingLLM --> StepFailed : found = false or LLM error
    CallingLLM --> RetryingWithHealedLocator : Candidate locator returned

    RetryingWithHealedLocator --> StepFailed : Retry failed (trigger AI Triage)
    RetryingWithHealedLocator --> EvaluatingConfidence : Retry succeeded (HEALED)

    EvaluatingConfidence --> AutoPromoted : confidence >= auto_promote_threshold
    EvaluatingConfidence --> PendingReview : confidence < auto_promote_threshold

    AutoPromoted --> CacheUpdated : Update test_steps + cached_action_plan_json
    PendingReview --> Approved : QA clicks Approve in Diff UI
    PendingReview --> Rejected : QA clicks Reject in Diff UI

    Approved --> CacheUpdated : Promote new locator to canonical step
    CacheUpdated --> [*]
    Rejected --> [*]
    StepPassed --> [*]
    StepFailed --> [*]
```

---

## 3. Flaky Test Detection & Auto-Quarantine Flow

```mermaid
flowchart TD
    Fail["Test Case Failed"] --> RetryCheck{"Retries remaining?\n(maxRetries > 0)"}
    RetryCheck -->|"YES"| Rerun["Re-run in fresh BrowserContext"]
    Rerun --> RerunRes{"Passed on Retry?"}
    RerunRes -->|"YES"| MarkFlaky["Mark Result: PASSED_ON_RETRY\nIncrement Flake Counter"]
    RerunRes -->|"NO"| RetryCheck

    RetryCheck -->|"NO"| ConfirmedFail["Mark Result: FAILED\nRun FAILURE_TRIAGE_V1"]
    MarkFlaky --> Threshold{"Flake Rate > Project Threshold?"}
    Threshold -->|"YES"| Quarantine["Auto-set test_cases.status = QUARANTINED\nNotify QA team; keep CI release gate green"]
    Threshold -->|"NO"| Track["Log flake telemetry to Analytics Dashboard"]
```
