package com.autoqa.studio.identity;

import com.autoqa.studio.rules.RulePackEntity;
import com.autoqa.studio.rules.RulePackRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    public static final String DEFAULT_TENANT_ID = "11111111-1111-1111-1111-111111111111";
    public static final String DEFAULT_ADMIN_EMAIL = "admin@autoqa.local";

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final RulePackRepository rulePackRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean seedEnabled;

    public DataSeeder(
            TenantRepository tenantRepository,
            UserRepository userRepository,
            RulePackRepository rulePackRepository,
            PasswordEncoder passwordEncoder,
            @Value("${autoqa.seed.enabled:true}") boolean seedEnabled
    ) {
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.rulePackRepository = rulePackRepository;
        this.passwordEncoder = passwordEncoder;
        this.seedEnabled = seedEnabled;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled) {
            return;
        }

        TenantEntity tenant = tenantRepository.findBySlug("default-enterprise")
                .orElseGet(() -> {
                    TenantEntity t = new TenantEntity();
                    t.setId(DEFAULT_TENANT_ID);
                    t.setName("Default Enterprise");
                    t.setSlug("default-enterprise");
                    t.setPlanTier("ENTERPRISE");
                    return tenantRepository.save(t);
                });

        if (userRepository.findByEmailIgnoreCase(DEFAULT_ADMIN_EMAIL).isEmpty()) {
            UserEntity admin = new UserEntity();
            admin.setTenantId(tenant.getId());
            admin.setEmail(DEFAULT_ADMIN_EMAIL);
            admin.setFullName("AutoQA Admin");
            admin.setPasswordHash(passwordEncoder.encode("Admin@123!"));
            admin.setRole("ADMIN");
            admin.setActive(true);
            userRepository.save(admin);
            log.info("Seeded default dev admin user: {}", DEFAULT_ADMIN_EMAIL);
        }

        seedRulePack(
                "ENTERPRISE_SAAS_DEFAULT",
                "Enterprise SaaS Default",
                "Prefer data-testid/ARIA role locators, auto-wait for loaders, and fail on HTTP 5xx.",
                "GENERAL",
                """
                [
                  {"ruleKey":"locator.preference","name":"Prefer Stable Locators","ruleType":"AI_INSTRUCTION","instructionText":"Always prefer data-testid, then ARIA role + accessible name, then label. Never generate absolute XPath."},
                  {"ruleKey":"wait.spinner","name":"Auto-Wait Loading Spinners","ruleType":"EXECUTABLE_GUARDRAIL","ruleConfig":{"hook":"PRE_STEP","kind":"WAIT_FOR_HIDDEN","selectors":[".loading-spinner","[aria-busy=\\"true\\"]",".ant-spin-spinning"]}},
                  {"ruleKey":"network.no5xx","name":"Fail on HTTP 5xx","ruleType":"EXECUTABLE_GUARDRAIL","ruleConfig":{"hook":"POST_STEP","kind":"FAIL_ON_HTTP_5XX","allowlistPatterns":[]}}
                ]
                """
        );
        seedRulePack(
                "PRODUCTION_SAFE_SMOKE",
                "Production Safe Smoke",
                "Blocks destructive clicks and mutating HTTP verbs when running against PROD environments.",
                "PROD_SAFETY",
                """
                [
                  {"ruleKey":"prod.blockDestructive","name":"Block Destructive Actions in PROD","ruleType":"EXECUTABLE_GUARDRAIL","ruleConfig":{"hook":"PRE_STEP","kind":"BLOCK_DESTRUCTIVE_IN_PROD","blockedTextPatterns":["Delete Account","Drop","Charge Card","Terminate"],"blockedHttpMethods":["DELETE"]}}
                ]
                """
        );
        seedRulePack(
                "STRICT_WCAG_21_AA",
                "Strict WCAG 2.1 AA",
                "Enforces zero critical accessibility violations via axe-core on audited pages.",
                "A11Y",
                """
                [
                  {"ruleKey":"a11y.zeroCritical","name":"Zero Critical WCAG Violations","ruleType":"EXECUTABLE_GUARDRAIL","ruleConfig":{"hook":"POST_STEP","kind":"A11Y_BUDGET","maxCritical":0,"maxSerious":2}}
                ]
                """
        );
        seedRulePack(
                "FINTECH_ZERO_ERROR",
                "FinTech Zero Console Error & SLA",
                "Fails on any uncaught JS error and enforces strict LCP & API latency budgets.",
                "PERFORMANCE",
                """
                [
                  {"ruleKey":"console.zeroUncaught","name":"Zero Uncaught Console Errors","ruleType":"EXECUTABLE_GUARDRAIL","ruleConfig":{"hook":"POST_STEP","kind":"FAIL_ON_CONSOLE_ERROR","allowlistPatterns":[]}},
                  {"ruleKey":"perf.slaBudget","name":"Strict LCP & API Latency Budget","ruleType":"EXECUTABLE_GUARDRAIL","ruleConfig":{"hook":"POST_STEP","kind":"SLA_BUDGET","maxLcpMs":2500,"maxApiLatencyMs":500}}
                ]
                """
        );
    }

    private void seedRulePack(String code, String name, String description, String category, String rulesJson) {
        if (rulePackRepository.findByCode(code).isPresent()) {
            return;
        }
        RulePackEntity pack = new RulePackEntity();
        pack.setCode(code);
        pack.setName(name);
        pack.setDescription(description);
        pack.setCategory(category);
        pack.setRulesJson(rulesJson.trim());
        pack.setSystemPack(true);
        rulePackRepository.save(pack);
    }
}
