# AutoQA Studio

**AutoQA Studio** is an AI-native, enterprise-grade QA Automation Studio built to author, execute, heal, and analyze automated tests across any SaaS or enterprise web and API application.

It combines **deterministic Playwright & HTTP execution** with **compile-once Action Plan caching** (\$0 LLM cost on repeat runs), **Accessibility-Tree self-healing locators**, a **4-tier Custom Testing Rules Engine**, and **multi-modal quality gates** (UI, API, Visual Regression, WCAG Accessibility, Core Web Vitals, and Enterprise Auth/RBAC).

---

## Why AutoQA Studio?

- **Compile Once, Run Deterministically (\$0 LLM Cost):** Natural-language scenarios + custom rules + live Playwright Accessibility Tree snapshots compile once into a cached JSON Action Plan (`cached_action_plan_json`). Repeat CI/regression runs skip the LLM completely.
- **Self-Healing Locators with Governance:** When SaaS UIs change, AutoQA Studio captures the live ARIA tree + masked DOM, proposes a replacement locator, retries once, and either auto-promotes above your confidence threshold or queues a side-by-side diff for human approval.
- **4-Tier Custom Testing Rules Engine:** Enforce both AI natural-language instructions and deterministic zero-LLM guardrails (custom spinner auto-waits, `PROD` destructive-action blocks, zero-console/5xx error policies, SLA budgets) inherited across `Workspace → Project → Suite → Case`.
- **10 Testing Disciplines in One Studio:** UI Functional/E2E, REST/GraphQL/Contract API, Hybrid UI+API & Network Mocking, Visual Regression, WCAG 2.1 AA Accessibility (`axe-core`), Performance & Core Web Vitals, Enterprise Auth/RBAC (`storageState` + TOTP MFA), Data-Driven JSON/CSV Batch, Cross-Browser/Viewport Matrix, and Exploratory/Flake Quarantine.
- **Zero Static `.env` Config for Suites:** App-level settings and encrypted LLM API keys live in MySQL (`app_settings`) with a First-Run Setup Wizard in the UI.

---

## Tech Stack

| Layer | Technology | Purpose |
|---|---|---|
| **Frontend** | React 18+, TypeScript (strict), Vite, Tailwind CSS | Test Authoring Studio, Custom Rules Studio, Live SSE Execution Console, Self-Healing & Visual Diff UI, Analytics Dashboard |
| **Backend** | Java 21, Spring Boot 3.x, Spring Web, Spring Data JPA, Spring Security, Virtual Threads | REST & SSE APIs, JWT + RBAC + multi-tenant isolation, async test orchestration, cron scheduling, CI webhooks |
| **Database** | MySQL 8.x + Flyway | Versioned relational schema for workspaces, encrypted settings/secrets, custom rules, cached action plans, runs, and audits |
| **UI & Multi-Modal Engine** | Playwright for Java (`com.microsoft.playwright:playwright`) + `axe-core` | Isolated `BrowserContext` execution (Chromium, Firefox, WebKit), ARIA snapshots, screenshots/traces/video, visual diffs, WCAG & Web Vitals |
| **API Engine** | Spring `WebClient` / Java `HttpClient` | REST & GraphQL requests, JSONPath, JSON Schema contract validation, variable chaining, response-time SLAs |
| **AI Intelligence Layer** | Provider-agnostic `LlmClient` (OpenAI, Gemini, Anthropic, Ollama) + Resilience4j | Strict JSON compilation, self-healing locator resolution, failure root-cause triage, URL explorer, API test generator |
| **Security** | AES-256-GCM (`CryptoService`), `SsrfGuard`, JWT/RBAC | Encrypted secret vault & LLM keys, secret redaction in logs/SSE/LLM, cloud metadata & private CIDR SSRF protection |
| **DevOps & Testing** | Docker Compose, Maven, Testcontainers (MySQL), JUnit 5 | Local & production containerization, integration tests, JUnit XML CI reports |

---

## Repository Structure

```text
autoqa-studio/
├── .antigravity/
│   └── rules.md                                      # Project-wide coding, Playwright, LLM & security guardrails
├── .agents/
│   └── skills/
│       └── autoqa-builder/
│           └── SKILL.md                              # Agent skill for building, extending & verifying each sprint
├── docs/
│   ├── ARCHITECTURE.md                               # System design, API contract & full MySQL 8 schema
│   ├── SPRINT_PLAN.md                                # 8-sprint end-to-end enterprise delivery roadmap
│   └── diagrams/
│       ├── 01-problem-vs-solution.md                 # QA pain points solved, caching cost flow & 10-discipline map
│       ├── 02-system-architecture.md                 # Full architecture, security boundary & MySQL ER diagram
│       ├── 03-execution-and-self-healing-flows.md    # Compile/run sequence, self-healing state machine & flake guard
│       └── 04-custom-rules-and-multimodal-qa.md      # 4-tier custom rules engine, multi-modal pipeline & matrix fan-out
└── prompts/
    ├── 01-antigravity-master-build.md                # Master prompt to scaffold & build the platform
    └── 02-llm-system-prompts.md                      # 5 versioned runtime system prompts for the Java backend
```

*(As Sprints 1–8 are executed, `backend/`, `frontend/`, and `docker-compose.yml` are scaffolded at the repository root.)*

---

## Delivery Roadmap

See [docs/SPRINT_PLAN.md](docs/SPRINT_PLAN.md) for detailed stories, deliverables, and exit gates:

1. **Sprint 1:** Foundation, MySQL 8 Flyway Schema, JWT/RBAC, AES-256-GCM, SSRF Guard & First-Run Setup Wizard
2. **Sprint 2:** Workspace, Encrypted Secrets Vault, 4-Tier Custom Testing Rules Engine & Authoring CRUD
3. **Sprint 3:** Deterministic Execution Engine (Playwright UI + HTTP/GraphQL API + Rule Guardrails) & Live SSE Console
4. **Sprint 4:** AI Intelligence Layer, Accessibility Tree Snapshots, Compile-Once Plan Caching & Explorers
5. **Sprint 5:** Self-Healing Locators (Diff Governance Queue) & AI Failure Root-Cause Triage
6. **Sprint 6:** Multi-Modal QA — Visual Regression, WCAG Accessibility (`axe-core`), Web Vitals, Auth/RBAC (`storageState` + TOTP) & Network Mocking
7. **Sprint 7:** Authoring Accelerators & Scale — Browser Recorder, OpenAPI/Postman Import, CSV/JSON Datasets & Cross-Browser Matrix
8. **Sprint 8:** Cron Scheduling, CI/CD Webhooks, JUnit XML, Flaky Auto-Quarantine, Analytics & Production Hardening

---

## Quick Start (Once Sprint 1 Is Scaffolded)

### Prerequisites
- **Java 21+** & **Maven 3.9+**
- **Node.js 20+** & **npm**
- **Docker** (for MySQL 8.x)

### 1. Start MySQL 8
```powershell
docker compose up -d
```

### 2. Install Playwright Browsers & Run Backend
```powershell
cd backend
mvn exec:java -e -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"
mvn spring-boot:run
```

### 3. Run Frontend Studio
```powershell
cd frontend
npm install
npm run dev
```

Open the Studio UI, sign in with the seeded dev account (`admin@autoqa.local`), and complete the First-Run Setup Wizard to configure your LLM provider.

---

## Building with Antigravity

This repository includes built-in guardrails and an agent skill so you can build sprint-by-sprint cleanly:
- **Guardrails:** `.antigravity/rules.md`
- **Build Skill:** `.agents/skills/autoqa-builder/SKILL.md`
- **Sprint Backlog:** `docs/SPRINT_PLAN.md`
- **Master Build Prompt:** `prompts/01-antigravity-master-build.md`
