# AutoQA Studio — Backend (Java 21 + Spring Boot 3)

Standalone backend repository for **AutoQA Studio** (polyrepo architecture).

## Tech Stack
- **Runtime:** Java 21 + Spring Boot 3.x + Maven
- **Database:** MySQL 8.x + Flyway Migrations
- **UI & Multi-Modal Runner:** Playwright for Java + `axe-core`
- **API Runner:** Spring `WebClient` / Java `HttpClient`
- **AI Gateway:** Provider-agnostic `LlmClient` (OpenAI, Gemini, Anthropic, Ollama) + Resilience4j
- **Security:** Spring Security + JWT/RBAC + AES-256-GCM (`CryptoService`) + `SsrfGuard`

## Package Structure
```text
src/main/java/com/autoqa/studio/
├── config/                  # Security, CORS, Virtual Threads, LLM & Playwright beans
├── common/                  # ProblemDetail exception handler, TenantContext, CryptoService, SsrfGuard
├── identity/                # Tenants, Users, JWT Auth, RBAC, DB-backed AppSettings
├── project/                 # Projects, Environments, EncryptedSecrets, AuthProfiles
├── rules/                   # 4-Tier Custom Testing Rules Engine & RulePacks
├── authoring/               # TestSuites, TestCases, TestSteps, Datasets, Importers, Recorder
├── execution/
│   ├── orchestrator/        # Async TestRunOrchestrator, MatrixRunner, SSE RunEventPublisher
│   ├── ui/                  # PlaywrightRunner, StepActionHandlers, ARIA Snapshot, DomSanitizer
│   ├── api/                 # ApiStepRunner, JSONPath & JSON Schema assertions
│   ├── guardrails/          # ExecutableRuleEnforcer (spinner waits, PROD blocks, SLAs)
│   └── multimodal/          # Visual Regression, axe-core A11y, Web Vitals, TOTP, Network Mocking
├── healing/                 # SelfHealingService, LocatorHealingEvent, Approval workflow
├── ai/                      # LlmClient, LlmGatewayService, PromptTemplateRegistry, FailureTriageService
├── scheduling/              # Cron TestSchedules & CI/CD Webhooks
└── reporting/               # Analytics, Flaky Auto-Quarantine & JUnit XML export
```

## Architecture & Sprint Docs
Canonical specs live in the sibling `autoqa-studio` specs repository (`../autoqa-studio/docs/ARCHITECTURE.md` and `../autoqa-studio/docs/SPRINT_PLAN.md`).
