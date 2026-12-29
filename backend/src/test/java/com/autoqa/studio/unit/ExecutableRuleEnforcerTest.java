package com.autoqa.studio.unit;

import com.autoqa.studio.execution.guardrails.ExecutableRuleEnforcer;
import com.autoqa.studio.rules.RuleResolutionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExecutableRuleEnforcerTest {

    private final ExecutableRuleEnforcer enforcer = new ExecutableRuleEnforcer(new ObjectMapper());

    @Test
    void blocksDestructiveActionInProdOnly() {
        var prodGuard = new RuleResolutionService.TestingRuleDto(
                "1", "PROJECT", "p1", "prod.blockDestructive", "Block Destructive",
                "EXECUTABLE_GUARDRAIL", null,
                "{\"hook\":\"PRE_STEP\",\"kind\":\"BLOCK_DESTRUCTIVE_IN_PROD\",\"blockedTextPatterns\":[\"Delete Account\"],\"blockedHttpMethods\":[\"DELETE\"]}",
                10, true, Instant.now()
        );

        assertThatThrownBy(() -> enforcer.enforcePreStep(List.of(prodGuard), "PROD", "CLICK", "Click Delete Account button", null))
                .isInstanceOf(ExecutableRuleEnforcer.GuardrailViolationException.class);

        assertThatCode(() -> enforcer.enforcePreStep(List.of(prodGuard), "QA", "CLICK", "Click Delete Account button", null))
                .doesNotThrowAnyException();
    }
}
