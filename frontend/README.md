# AutoQA Studio — Frontend UI (React 18 + TypeScript + Vite)

Standalone frontend repository for **AutoQA Studio** (polyrepo architecture).

## Tech Stack
- **Framework:** React 18+ + TypeScript (strict mode)
- **Build Tool:** Vite
- **Styling:** Tailwind CSS + Lucide Icons
- **Real-Time:** Server-Sent Events (SSE) for live test execution console

## Folder Structure
```text
src/
├── api/                     # Typed REST & SSE clients (uses VITE_API_BASE_URL)
├── types/                   # Shared TypeScript interfaces matching backend DTOs
├── hooks/                   # Custom hooks (useSseRunStream, useAuth, etc.)
├── layouts/                 # AppShell, Sidebar, TopBar, AuthLayout
├── components/              # Reusable UI primitives (badges, modals, diff & JSON viewers)
├── styles/                  # Tailwind config & design tokens
└── features/
    ├── onboarding/          # First-Run Setup Wizard (/api/v1/settings/status)
    ├── auth/                # Login & JWT session handling
    ├── projects/            # Projects, Environments, Secret Vault & Auth Profiles
    ├── rules/               # 4-Tier Custom Testing Rules & Rule Packs Studio
    ├── studio/              # AI NL Authoring, Cached Plan Badge, Visual Step & Dataset Editor
    ├── runs/                # Live SSE Execution Console, Screenshots, Traces & AI Triage Cards
    ├── healing/             # Self-Healing Locator Diff & Approve/Reject Queue
    ├── visual/              # Visual Regression Diff & Baseline Approval UI
    ├── schedules/           # Cron Schedules & CI/CD Webhook Snippets
    └── analytics/           # Pass/Fail Trends, Flaky Quarantine, WCAG/Web Vitals & LLM Cost
```

## Architecture & Sprint Docs
Canonical specs live in the sibling `autoqa-studio` specs repository (`../autoqa-studio/docs/ARCHITECTURE.md` and `../autoqa-studio/docs/SPRINT_PLAN.md`).
