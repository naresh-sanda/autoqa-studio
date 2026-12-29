-- ============================================================================
-- AutoQA Studio — Sprint 1 Dev Seed Data (Idempotent)
-- Note: Admin user password hash is created via Spring Boot DataSeeder (BCrypt)
-- ============================================================================

USE autoqa_studio;

INSERT IGNORE INTO tenants (id, name, slug, plan_tier)
VALUES ('11111111-1111-1111-1111-111111111111', 'Default Enterprise', 'default-enterprise', 'ENTERPRISE');

INSERT IGNORE INTO projects (id, tenant_id, name, description, global_rules, app_type, auto_heal_enabled, auto_promote_threshold, default_browser, default_timeout_ms)
VALUES (
    '22222222-2222-2222-2222-222222222222',
    '11111111-1111-1111-1111-111111111111',
    'Demo SaaS Application',
    'Sample enterprise SaaS project seeded in Sprint 1.',
    'Always prefer data-testid or ARIA role locators. Wait for loading spinners to disappear before assertions.',
    'WEB_SAAS',
    1,
    0.90,
    'CHROMIUM',
    15000
);

INSERT IGNORE INTO environments (id, project_id, name, base_url, api_base_url, is_default)
VALUES (
    '33333333-3333-3333-3333-333333333333',
    '22222222-2222-2222-2222-222222222222',
    'QA',
    'https://demo.playwright.dev/todomvc',
    'https://jsonplaceholder.typicode.com',
    1
);

INSERT IGNORE INTO test_suites (id, tenant_id, project_id, name, description, tags_json)
VALUES (
    '44444444-4444-4444-4444-444444444444',
    '11111111-1111-1111-1111-111111111111',
    '22222222-2222-2222-2222-222222222222',
    'Core Smoke Suite',
    'Baseline smoke tests verifying login and critical SaaS flows.',
    JSON_ARRAY('smoke', 'p0')
);
