package com.autoqa.studio.unit;

import com.autoqa.studio.rules.RuleResolutionService;
import com.autoqa.studio.rules.TestingRuleEntity;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RuleResolutionServiceTest {

    private final RuleResolutionService service = new RuleResolutionService(null, null, new ObjectMapper());

    @Test
    void mergesFourTiersWithNarrowerScopeOverrideAndSuppression() {
        TestingRuleEntity wsLocator = rule("WORKSPACE", "locator.pref", "AI_INSTRUCTION", "Use ARIA roles", null, 10, true);
        TestingRuleEntity wsConsole = rule("WORKSPACE", "console.noErrors", "EXECUTABLE_GUARDRAIL", null, "{\"kind\":\"FAIL_ON_CONSOLE_ERROR\"}", 20, true);

        // Project overrides locator.pref
        TestingRuleEntity projLocator = rule("PROJECT", "locator.pref", "AI_INSTRUCTION", "Use data-testid first", null, 10, true);
        // Suite adds prod safety guardrail
        TestingRuleEntity suiteProd = rule("SUITE", "prod.guard", "EXECUTABLE_GUARDRAIL", null, "{\"kind\":\"BLOCK_DESTRUCTIVE_IN_PROD\"}", 30, true);
        // Case disables console.noErrors for a known legacy page
        TestingRuleEntity caseSuppress = rule("CASE", "console.noErrors", "EXECUTABLE_GUARDRAIL", null, "{}", 20, false);

        var effective = service.mergeTiers(
                List.of(wsLocator, wsConsole),
                List.of(projLocator),
                List.of(suiteProd),
                List.of(caseSuppress)
        );

        assertThat(effective.aiInstructions()).hasSize(1);
        assertThat(effective.aiInstructions().get(0).instructionText()).isEqualTo("Use data-testid first");

        assertThat(effective.executableGuardrails()).hasSize(1);
        assertThat(effective.executableGuardrails().get(0).ruleKey()).isEqualTo("prod.guard");
        assertThat(effective.aiRulesFingerprint()).hasSize(64);
    }

    private static TestingRuleEntity rule(
            String scope, String key, String type, String instruction, String config, int priority, boolean enabled
    ) {
        TestingRuleEntity e = new TestingRuleEntity();
        e.setId(scope + "-" + key);
        e.setScopeLevel(scope);
        e.setScopeId("scope-1");
        e.setRuleKey(key);
        e.setName(key);
        e.setRuleType(type);
        e.setInstructionText(instruction);
        e.setRuleConfigJson(config);
        e.setPriority(priority);
        e.setEnabled(enabled);
        return e;
    }
}
