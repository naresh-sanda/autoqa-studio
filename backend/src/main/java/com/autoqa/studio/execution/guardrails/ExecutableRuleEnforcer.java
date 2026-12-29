package com.autoqa.studio.execution.guardrails;

import com.autoqa.studio.rules.RuleResolutionService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class ExecutableRuleEnforcer {

    private final ObjectMapper objectMapper;

    public ExecutableRuleEnforcer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void enforcePreStep(
            List<RuleResolutionService.TestingRuleDto> guardrails,
            String environmentName,
            String actionType,
            String intentDescription,
            String httpMethod
    ) {
        boolean isProd = environmentName != null && environmentName.toUpperCase(Locale.ROOT).contains("PROD");
        for (var rule : guardrails) {
            JsonNode cfg = parseConfig(rule.ruleConfigJson());
            if (cfg == null || !"PRE_STEP".equalsIgnoreCase(cfg.path("hook").asText())) continue;

            if ("BLOCK_DESTRUCTIVE_IN_PROD".equalsIgnoreCase(cfg.path("kind").asText()) && isProd) {
                if (httpMethod != null && cfg.has("blockedHttpMethods")) {
                    for (JsonNode m : cfg.get("blockedHttpMethods")) {
                        if (httpMethod.equalsIgnoreCase(m.asText())) {
                            throw new GuardrailViolationException(
                                    rule.ruleKey(),
                                    "Blocked destructive HTTP method " + httpMethod + " in PROD environment"
                            );
                        }
                    }
                }
                String combined = ((actionType != null ? actionType : "") + " " +
                        (intentDescription != null ? intentDescription : "")).toLowerCase(Locale.ROOT);
                if (cfg.has("blockedTextPatterns")) {
                    for (JsonNode p : cfg.get("blockedTextPatterns")) {
                        if (combined.contains(p.asText().toLowerCase(Locale.ROOT))) {
                            throw new GuardrailViolationException(
                                    rule.ruleKey(),
                                    "Blocked destructive action matching '" + p.asText() + "' in PROD environment"
                            );
                        }
                    }
                }
            }
        }
    }

    public List<String> extractWaitForHiddenSelectors(List<RuleResolutionService.TestingRuleDto> guardrails) {
        List<String> selectors = new ArrayList<>();
        for (var rule : guardrails) {
            JsonNode cfg = parseConfig(rule.ruleConfigJson());
            if (cfg != null && "WAIT_FOR_HIDDEN".equalsIgnoreCase(cfg.path("kind").asText()) && cfg.has("selectors")) {
                for (JsonNode s : cfg.get("selectors")) {
                    if (!s.asText().isBlank()) selectors.add(s.asText());
                }
            }
        }
        return selectors;
    }

    public void enforcePostStep(
            List<RuleResolutionService.TestingRuleDto> guardrails,
            List<String> consoleErrors,
            List<String> network5xxErrors,
            long apiLatencyMs
    ) {
        for (var rule : guardrails) {
            JsonNode cfg = parseConfig(rule.ruleConfigJson());
            if (cfg == null || !"POST_STEP".equalsIgnoreCase(cfg.path("hook").asText())) continue;
            String kind = cfg.path("kind").asText();

            if ("FAIL_ON_HTTP_5XX".equalsIgnoreCase(kind) && network5xxErrors != null && !network5xxErrors.isEmpty()) {
                throw new GuardrailViolationException(
                        rule.ruleKey(),
                        "Guardrail violated: unexpected HTTP 5xx detected (" + network5xxErrors.get(0) + ")"
                );
            }
            if ("FAIL_ON_CONSOLE_ERROR".equalsIgnoreCase(kind) && consoleErrors != null && !consoleErrors.isEmpty()) {
                throw new GuardrailViolationException(
                        rule.ruleKey(),
                        "Guardrail violated: uncaught browser console error (" + consoleErrors.get(0) + ")"
                );
            }
            if ("SLA_BUDGET".equalsIgnoreCase(kind) && apiLatencyMs > 0) {
                long maxApiMs = cfg.path("maxApiLatencyMs").asLong(0);
                if (maxApiMs > 0 && apiLatencyMs > maxApiMs) {
                    throw new GuardrailViolationException(
                            rule.ruleKey(),
                            "API latency SLA breached: " + apiLatencyMs + "ms > " + maxApiMs + "ms"
                    );
                }
            }
        }
    }

    private JsonNode parseConfig(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readTree(json);
        } catch (Exception ex) {
            return null;
        }
    }

    public static class GuardrailViolationException extends RuntimeException {
        private final String ruleKey;

        public GuardrailViolationException(String ruleKey, String message) {
            super(message);
            this.ruleKey = ruleKey;
        }

        public String getRuleKey() { return ruleKey; }
    }
}
