-- ============================================================================
-- AutoQA Studio — Sprint 2 Built-in Rule Packs Seed (Idempotent)
-- ============================================================================

USE autoqa_studio;

INSERT IGNORE INTO rule_packs (id, tenant_id, code, name, description, category, rules_json, is_system)
VALUES
(
    'a1111111-1111-1111-1111-111111111111',
    NULL,
    'ENTERPRISE_SAAS_DEFAULT',
    'Enterprise SaaS Default',
    'Prefer data-testid/ARIA role locators, auto-wait for common loaders, and fail on unexpected HTTP 5xx.',
    'GENERAL',
    JSON_ARRAY(
        JSON_OBJECT('ruleKey', 'locator.preference', 'name', 'Prefer Stable Locators', 'ruleType', 'AI_INSTRUCTION', 'instructionText', 'Always prefer data-testid, then ARIA role + accessible name, then label. Never generate absolute XPath.'),
        JSON_OBJECT('ruleKey', 'wait.spinner', 'name', 'Auto-Wait Loading Spinners', 'ruleType', 'EXECUTABLE_GUARDRAIL', 'ruleConfig', JSON_OBJECT('hook', 'PRE_STEP', 'kind', 'WAIT_FOR_HIDDEN', 'selectors', JSON_ARRAY('.loading-spinner', '[aria-busy=\"true\"]', '.ant-spin-spinning'))),
        JSON_OBJECT('ruleKey', 'network.no5xx', 'name', 'Fail on HTTP 5xx', 'ruleType', 'EXECUTABLE_GUARDRAIL', 'ruleConfig', JSON_OBJECT('hook', 'POST_STEP', 'kind', 'FAIL_ON_HTTP_5XX', 'allowlistPatterns', JSON_ARRAY()))
    ),
    1
),
(
    'a2222222-2222-2222-2222-222222222222',
    NULL,
    'PRODUCTION_SAFE_SMOKE',
    'Production Safe Smoke',
    'Blocks destructive clicks and mutating HTTP verbs when running against PROD environments.',
    'PROD_SAFETY',
    JSON_ARRAY(
        JSON_OBJECT('ruleKey', 'prod.blockDestructive', 'name', 'Block Destructive Actions in PROD', 'ruleType', 'EXECUTABLE_GUARDRAIL', 'ruleConfig', JSON_OBJECT('hook', 'PRE_STEP', 'kind', 'BLOCK_DESTRUCTIVE_IN_PROD', 'blockedTextPatterns', JSON_ARRAY('Delete Account', 'Drop', 'Charge Card', 'Terminate'), 'blockedHttpMethods', JSON_ARRAY('DELETE')))
    ),
    1
),
(
    'a3333333-3333-3333-3333-333333333333',
    NULL,
    'STRICT_WCAG_21_AA',
    'Strict WCAG 2.1 AA',
    'Enforces zero critical accessibility violations via axe-core on audited pages.',
    'A11Y',
    JSON_ARRAY(
        JSON_OBJECT('ruleKey', 'a11y.zeroCritical', 'name', 'Zero Critical WCAG Violations', 'ruleType', 'EXECUTABLE_GUARDRAIL', 'ruleConfig', JSON_OBJECT('hook', 'POST_STEP', 'kind', 'A11Y_BUDGET', 'maxCritical', 0, 'maxSerious', 2))
    ),
    1
),
(
    'a4444444-4444-4444-4444-444444444444',
    NULL,
    'FINTECH_ZERO_ERROR',
    'FinTech Zero Console Error & SLA',
    'Fails on any uncaught browser JS error and enforces strict Web Vitals / API SLA budgets.',
    'PERFORMANCE',
    JSON_ARRAY(
        JSON_OBJECT('ruleKey', 'console.zeroUncaught', 'name', 'Zero Uncaught Console Errors', 'ruleType', 'EXECUTABLE_GUARDRAIL', 'ruleConfig', JSON_OBJECT('hook', 'POST_STEP', 'kind', 'FAIL_ON_CONSOLE_ERROR', 'allowlistPatterns', JSON_ARRAY())),
        JSON_OBJECT('ruleKey', 'perf.slaBudget', 'name', 'Strict LCP & API Latency Budget', 'ruleType', 'EXECUTABLE_GUARDRAIL', 'ruleConfig', JSON_OBJECT('hook', 'POST_STEP', 'kind', 'SLA_BUDGET', 'maxLcpMs', 2500, 'maxApiLatencyMs', 500))
    ),
    1
);
