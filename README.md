# AutoQA Studio

**AutoQA Studio** is an AI-native, enterprise-grade QA Automation Studio built to author, execute, self-heal, and analyze automated tests across any SaaS or enterprise web and API application.

It combines **deterministic Playwright & HTTP/GraphQL execution** with **compile-once Action Plan caching** (\$0 LLM cost on repeat runs), **Accessibility-Tree self-healing locators**, a **4-tier Custom Testing Rules Engine**, and **multi-modal quality gates** (UI, API, Visual Regression, WCAG 2.1 AA Accessibility, Core Web Vitals, and Enterprise Auth/RBAC with TOTP MFA).

---

## Core Capabilities

- **Compile-Once Action Plan Caching (\$0 LLM Repeat Runs):** Natural-language scenarios + custom AI rules + live Playwright Accessibility Tree snapshots compile once into a cached JSON Action Plan (`cached_action_plan_json`). Repeat CI/regression runs execute deterministically with zero LLM calls.
- **Self-Healing Locators with Governance:** On UI locator timeout, AutoQA Studio captures the live ARIA tree + masked DOM, proposes a replacement locator (`SELF_HEAL_LOCATOR_V1`), retries once, and either auto-promotes above your confidence threshold or queues a side-by-side diff for human Approve/Reject review.
- **4-Tier Custom Testing Rules Engine:** Inherited & overridable across `Workspace → Project → Suite → Case`, combining:
  - **AI Instructions** (injected into LLM compilation, exploration & self-healing prompts).
  - **Deterministic Executable Guardrails (\$0 LLM):** custom spinner/loader auto-waits, `PROD` destructive-action blockers, zero-console-error / HTTP 5xx policies, and SLA/WCAG budgets — plus 4 built-in Rule Packs (*Enterprise SaaS Default*, *Production Safe Smoke*, *Strict WCAG 2.1 AA*, *FinTech Zero-Error*).
- **10 Testing Disciplines in One Studio:** UI Functional/E2E, REST/GraphQL/Contract API, Hybrid UI+API, Visual Regression (`VisualDiffEngine`), WCAG 2.1 AA Accessibility (`axe-core`), Performance & Core Web Vitals, Enterprise Auth/RBAC (`storageState` + RFC 6238 `TotpGenerator`), Data-Driven JSON/CSV Batch (`inputKey`), Cross-Browser/Viewport Matrix, and Cron/CI Webhooks with JUnit XML export.
- **Zero Static `.env` Config for Suites or LLM Keys:** Studio-level settings and encrypted LLM API keys live in MySQL (`app_settings`) and are configured from the React **First-Run Setup Wizard** (`/api/v1/settings/status`).

---

## Tech Stack

| Layer | Technology | Purpose |
|---|---|---|
| **Frontend** | React 18, TypeScript (strict), Vite 6, Tailwind CSS 3, Lucide Icons | Studio UI, Custom Rules Studio, Live SSE Execution Console, Self-Healing Diff Queue, Multi-Modal Audits, Schedules & Analytics |
| **Backend** | Java 21, Spring Boot 3.4, Spring Web, Spring Data JPA, Spring Security, Virtual Threads | Multi-tenant REST & SSE APIs, JWT/RBAC, async test orchestration, cron scheduling, CI webhooks, JUnit XML export |
| **Database** | MySQL 8.4 + Flyway (`V1`–`V4`) | Versioned relational schema + sprint-by-sprint standalone SQL scripts under `backend/db/scripts/` |
| **UI & Multi-Modal Engine** | Playwright for Java (`1.49.0`), `VisualDiffEngine`, `TotpGenerator` | Isolated `BrowserContext` (Chromium/Firefox/WebKit), ARIA snapshots, screenshots/traces, pixel-diff visual regression, TOTP MFA |
| **API Engine** | Java 21 `HttpClient` + Jayway `JsonPath` | REST/GraphQL requests, status/JSONPath/SLA assertions, response variable extraction (`{{vars.*}}`), OpenAPI 3.x importer |
| **AI Intelligence Layer** | Provider-agnostic `LlmGatewayService` (OpenAI, Gemini, Anthropic, Ollama, Mock) | Strict JSON compilation, self-healing locators, failure root-cause triage, URL explorer, API test generator, `llm_audit_logs` |
| **Security** | AES-256-GCM (`CryptoService`), `SsrfGuard`, JWT + RBAC (`ADMIN`, `QA_ENGINEER`, `VIEWER`) | Encrypted secret vault & LLM keys, secret redaction in logs/SSE/LLM, cloud metadata & private CIDR SSRF blocking |
| **Containerization** | Docker & Docker Compose (Multi-stage Maven/Playwright + Vite/Nginx) | One-command full-stack deployment |

---

## Repository Structure

```text
autoqa-studio/
├── .antigravity/
│   └── rules.md                                      # Canonical coding, Playwright, LLM & security guardrails
├── .agents/
│   └── skills/
│       └── autoqa-builder/
│           └── SKILL.md                              # Agent build & verification skill
├── backend/                                          # Java 21 + Spring Boot 3 Backend
│   ├── Dockerfile                                    # Multi-stage Maven + Playwright Java container
│   ├── pom.xml
│   ├── db/scripts/                                   # Sprint-by-sprint standalone MySQL 8 scripts
│   │   ├── README.md                                 # Sprint-to-Flyway tracker
│   │   ├── sprint-01/                                # Core 15 tables + dev seed
│   │   ├── sprint-02/                                # Custom rules + 4 built-in rule packs
│   │   ├── sprint-06/                                # Visual, A11y, Web Vitals & Auth Profiles
│   │   └── sprint-07/                                # Datasets & Execution Matrix
│   └── src/
│       ├── main/java/com/autoqa/studio/
│       │   ├── config/                               # SecurityConfig, CORS, JWT
│       │   ├── common/                               # TenantContext, CryptoService, SsrfGuard, ProblemDetail handler
│       │   ├── identity/                             # Tenants, Users, AuthController, AppSettings, DataSeeder
│       │   ├── project/                              # Projects, Environments, EncryptedSecrets
│       │   ├── rules/                                # 4-Tier RuleResolutionService, RulePacks, RuleController
│       │   ├── authoring/                            # Suites, Cases, Steps, Datasets, OpenAPI Importer, Matrix
│       │   ├── execution/                            # PlaywrightRunner, ApiStepRunner, ExecutableRuleEnforcer,
│       │   │                                         # AccessibilitySnapshotExtractor, VisualDiffEngine, TotpGenerator,
│       │   │                                         # TestRunOrchestrator & SSE RunEventPublisher
│       │   ├── healing/                              # SelfHealingService & Diff Governance Controller
│       │   ├── ai/                                   # PromptTemplateRegistry, LlmGatewayService, AiAuthoringService, FailureTriageService
│       │   ├── scheduling/                           # Cron Schedules & CI/CD Webhook Controller
│       │   └── reporting/                            # JUnit XML Export & Project Analytics Controller
│       ├── main/resources/
│       │   ├── application.yml
│       │   ├── db/migration/                         # Flyway V1..V4 migrations
│       │   └── prompts/                              # 5 versioned runtime LLM system prompts
│       └── test/java/com/autoqa/studio/              # Unit & MockMvc integration tests
├── frontend/                                         # React 18 + TypeScript + Vite + Tailwind UI
│   ├── Dockerfile                                    # Multi-stage Vite build + Nginx server
│   ├── package.json
│   ├── .env.example
│   └── src/
│       ├── api/                                      # Typed REST & SSE clients
│       ├── types/                                    # Shared TypeScript DTO interfaces
│       ├── layouts/AppShell.tsx                      # Main Studio Shell & Workspace navigation
│       └── features/                                 # auth, onboarding, projects, rules, studio, runs, healing, visual, schedules, analytics
├── docs/
│   ├── ARCHITECTURE.md                               # System design, API contract & full MySQL 8 DDL
│   ├── SPRINT_PLAN.md                                # 8-sprint enterprise delivery roadmap
│   └── diagrams/                                     # Problem-vs-solution, architecture, ER, self-healing & rules Mermaid diagrams
├── prompts/
│   ├── 01-antigravity-master-build.md
│   └── 02-llm-system-prompts.md
├── docker-compose.yml                                # Full-stack MySQL 8 + Backend + Frontend deployment
├── .gitignore
└── README.md
```

---

## Deployment & Running Locally

### Option 1: One-Command Full Stack via Docker Compose (Recommended)

Requires **Docker Desktop** (or Docker Engine + Compose v2). No local Java, Maven, Node, or Playwright install needed.

```powershell
git clone https://github.com/naresh-sanda/autoqa-studio.git
cd autoqa-studio
docker compose up --build -d
```

Services started:
- **Frontend Studio UI:** http://localhost:5173
- **Backend REST & SSE API:** http://localhost:8080/api/v1
  - Health Check: http://localhost:8080/api/v1/health
- **MySQL 8.4 Database:** `localhost:3306` (`autoqa_studio`, user `autoqa`, password `autoqa_dev_password`)

To view logs or stop:
```powershell
docker compose logs -f backend
docker compose down
```

---

### Option 2: Local Development (MySQL in Docker + Local Backend & Frontend)

#### Prerequisites
- **Java 21+** (JDK 21) & **Maven 3.9+**
- **Node.js 20+** & **npm**
- **Docker** (for MySQL 8.4)

#### 1. Start MySQL 8.4 Only
```powershell
docker compose up -d mysql
```
*(Flyway automatically applies `V1`–`V4` migrations on backend startup. If you prefer manual DBA execution, see `backend/db/scripts/README.md`.)*

#### 2. Install Playwright Chromium & Start Backend
```powershell
cd backend
mvn exec:java -e -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"
mvn spring-boot:run
```

#### 3. Start Frontend Dev Server
```powershell
cd frontend
cp .env.example .env
npm install
npm run dev
```

Open http://localhost:5173.

---

### First-Time Login & Studio Onboarding

When running with default dev seeding (`AUTOQA_SEED_ENABLED=true`), a default tenant and admin account are automatically created:

| Field | Default Dev Value |
|---|---|
| **Studio URL** | http://localhost:5173 |
| **Email** | `admin@autoqa.local` |
| **Password** | `Admin@123!` |
| **Role / Tenant** | `ADMIN` / `Default Enterprise` |

On first sign-in, the **Studio Initial Setup Wizard** opens automatically to let you pick your LLM provider (`OPENAI`, `GEMINI`, `ANTHROPIC`, `OLLAMA`, or `MOCK` for offline dev) and save your API key encrypted with **AES-256-GCM** directly in MySQL.

---

## Production Environment Variables

Override these in `docker-compose.yml`, Kubernetes Secrets, or your cloud runtime before deploying to production:

| Variable | Default (Dev) | Production Recommendation |
|---|---|---|
| `AUTOQA_DB_URL` | `jdbc:mysql://localhost:3306/autoqa_studio?...` | Point to managed MySQL 8 (RDS / Cloud SQL) with TLS enabled |
| `AUTOQA_DB_USER` | `autoqa` | Dedicated least-privilege DB user |
| `AUTOQA_DB_PASSWORD` | `autoqa_dev_password` | Strong secret from secret manager |
| `AUTOQA_JWT_SECRET` | `dev-only-...` | High-entropy 256-bit random secret |
| `AUTOQA_MASTER_KEY` | `dev-only-...` | High-entropy 256-bit key for AES-256-GCM secret vault & LLM keys |
| `AUTOQA_CORS_ORIGINS` | `http://localhost:5173,http://localhost:3000` | Your production Studio UI origin(s) |
| `AUTOQA_SSRF_ALLOW_PRIVATE` | `false` | Keep `false` unless testing internal VPN apps; prefer `AUTOQA_SSRF_ALLOWED_HOSTS` |
| `AUTOQA_SSRF_ALLOWED_HOSTS` | *(empty)* | Comma-separated internal hostnames explicitly permitted for testing |
| `AUTOQA_SEED_ENABLED` | `true` | Set `false` in production after initial bootstrap |
| `VITE_API_BASE_URL` | `http://localhost:8080/api/v1` | Public HTTPS URL of your backend API |

---

## Key REST & SSE API Endpoints

| Area | Endpoint | Method |
|---|---|---|
| **Auth & Settings** | `/api/v1/auth/login`, `/api/v1/auth/me` | `POST`, `GET` |
| **Dynamic Settings** | `/api/v1/settings/status`, `/api/v1/settings` | `GET`, `PUT` |
| **Projects & Vault** | `/api/v1/projects`, `/{id}/environments`, `/{id}/secrets`, `/{id}/auth-profiles` | `GET`, `POST`, `PUT`, `DELETE` |
| **Custom Rules** | `/api/v1/rules`, `/api/v1/rules/effective`, `/api/v1/rule-packs`, `/api/v1/rule-packs/{code}/apply` | `GET`, `POST`, `DELETE` |
| **Authoring** | `/api/v1/projects/{id}/suites`, `/api/v1/suites/{id}/cases`, `/api/v1/cases/{id}/steps` | `GET`, `POST`, `PUT`, `DELETE` |
| **Datasets & Import** | `/api/v1/projects/{id}/datasets`, `/api/v1/projects/{id}/import/openapi` | `GET`, `POST` |
| **AI Engine** | `/api/v1/cases/{id}/compile`, `/api/v1/ai/generate-steps`, `/api/v1/ai/explore-url`, `/api/v1/ai/generate-api-tests` | `POST` |
| **Execution & SSE** | `/api/v1/runs`, `/api/v1/runs/matrix`, `/api/v1/runs/{id}`, `/api/v1/runs/{id}/stream` (SSE) | `POST`, `GET` |
| **Self-Healing** | `/api/v1/healing/events`, `/api/v1/healing/events/{id}/decision` | `GET`, `POST` |
| **CI/CD & Reports** | `/api/v1/projects/{id}/schedules`, `/api/v1/webhooks/ci/trigger`, `/api/v1/runs/{id}/junit.xml`, `/api/v1/projects/{id}/analytics` | `GET`, `POST`, `PATCH` |

---

## CI/CD Integration Example (GitHub Actions / Jenkins)

```bash
# Trigger a suite run from your CI pipeline
RUN_ID=$(curl -s -X POST https://your-autoqa-host/api/v1/webhooks/ci/trigger \
  -H "Authorization: Bearer $AUTOQA_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "projectId": "<PROJECT_ID>",
    "suiteId": "<SUITE_ID>",
    "environmentId": "<ENV_ID>",
    "browser": "CHROMIUM",
    "gitBranch": "main",
    "gitCommit": "'"$GITHUB_SHA"'"
  }' | jq -r '.id')

# Download JUnit XML report for CI test summary
curl -H "Authorization: Bearer $AUTOQA_TOKEN" \
  "https://your-autoqa-host/api/v1/runs/$RUN_ID/junit.xml" -o autoqa-junit.xml
```

---

## Running Automated Tests

```powershell
# Backend unit & MockMvc integration tests (H2 MySQL mode)
cd backend
mvn test

# Frontend TypeScript check & production build
cd frontend
npm run build
```

---

## Documentation & Diagrams

- [Architecture & MySQL 8 Schema](docs/ARCHITECTURE.md)
- [8-Sprint Enterprise Delivery Plan](docs/SPRINT_PLAN.md)
- [QA Problems Solved & Caching Cost Flow](docs/diagrams/01-problem-vs-solution.md)
- [System Architecture, Security Boundary & ER Diagram](docs/diagrams/02-system-architecture.md)
- [Execution, Self-Healing State Machine & Flake Guard Flows](docs/diagrams/03-execution-and-self-healing-flows.md)
- [4-Tier Custom Testing Rules & Multi-Modal QA Pipeline](docs/diagrams/04-custom-rules-and-multimodal-qa.md)
- [Runtime LLM System Prompts](prompts/02-llm-system-prompts.md)
