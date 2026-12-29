package com.autoqa.studio.execution.orchestrator;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class VariableResolver {

    private static final Pattern TOKEN = Pattern.compile("\\{\\{\\s*(env|secret|vars|input)\\.([a-zA-Z0-9_.-]+)\\s*}}");

    private final ObjectMapper objectMapper;

    public VariableResolver(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public record ResolutionContext(
            Map<String, String> envVars,
            Map<String, String> secrets,
            Map<String, Object> datasetInputs,
            Map<String, String> runtimeVars
    ) {
        public static ResolutionContext empty() {
            return new ResolutionContext(Map.of(), Map.of(), Map.of(), new HashMap<>());
        }
    }

    public Map<String, Object> parseJsonMap(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return Collections.emptyMap();
        }
    }

    public String resolveStepInput(String inputKey, String literalTemplate, ResolutionContext ctx) {
        if (inputKey != null && !inputKey.isBlank() && ctx.datasetInputs().containsKey(inputKey)) {
            Object val = ctx.datasetInputs().get(inputKey);
            return val != null ? resolveTemplate(String.valueOf(val), ctx) : "";
        }
        return resolveTemplate(literalTemplate, ctx);
    }

    public String resolveTemplate(String template, ResolutionContext ctx) {
        if (template == null || template.isEmpty()) {
            return template;
        }
        Matcher matcher = TOKEN.matcher(template);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String namespace = matcher.group(1);
            String key = matcher.group(2);
            String replacement = switch (namespace) {
                case "env" -> ctx.envVars().getOrDefault(key, matcher.group(0));
                case "secret" -> ctx.secrets().getOrDefault(key, matcher.group(0));
                case "vars" -> ctx.runtimeVars().getOrDefault(key, matcher.group(0));
                case "input" -> {
                    Object val = ctx.datasetInputs().get(key);
                    yield val != null ? String.valueOf(val) : matcher.group(0);
                }
                default -> matcher.group(0);
            };
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    public String redactSecrets(String text, Map<String, String> resolvedSecrets) {
        if (text == null || text.isEmpty() || resolvedSecrets == null || resolvedSecrets.isEmpty()) {
            return text;
        }
        String sanitized = text;
        for (String secretValue : resolvedSecrets.values()) {
            if (secretValue != null && secretValue.length() >= 4) {
                sanitized = sanitized.replace(secretValue, "[REDACTED_SECRET]");
            }
        }
        return sanitized;
    }
}
