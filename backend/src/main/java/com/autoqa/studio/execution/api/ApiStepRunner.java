package com.autoqa.studio.execution.api;

import com.autoqa.studio.authoring.TestStepEntity;
import com.autoqa.studio.common.SsrfGuard;
import com.autoqa.studio.execution.orchestrator.VariableResolver;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Iterator;
import java.util.Map;

@Component
public class ApiStepRunner {

    public static final class ApiSessionState {
        private int lastStatusCode;
        private String lastResponseBody;
        private long lastLatencyMs;

        public int getLastStatusCode() { return lastStatusCode; }
        public String getLastResponseBody() { return lastResponseBody; }
        public long getLastLatencyMs() { return lastLatencyMs; }
    }

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();
    private final SsrfGuard ssrfGuard;
    private final VariableResolver variableResolver;
    private final ObjectMapper objectMapper;

    public ApiStepRunner(SsrfGuard ssrfGuard, VariableResolver variableResolver, ObjectMapper objectMapper) {
        this.ssrfGuard = ssrfGuard;
        this.variableResolver = variableResolver;
        this.objectMapper = objectMapper;
    }

    public boolean supports(String actionType) {
        return switch (actionType) {
            case "API_REQUEST", "ASSERT_STATUS", "ASSERT_JSON_PATH", "ASSERT_RESPONSE_TIME" -> true;
            default -> false;
        };
    }

    public long execute(
            TestStepEntity step,
            VariableResolver.ResolutionContext ctx,
            ApiSessionState state
    ) throws Exception {
        String action = step.getActionType();
        JsonNode config = parseConfig(step.getConfigJson());

        return switch (action) {
            case "API_REQUEST" -> executeHttpRequest(step, config, ctx, state);
            case "ASSERT_STATUS" -> {
                int expected = Integer.parseInt(variableResolver.resolveStepInput(step.getInputKey(), step.getInputValue(), ctx).trim());
                if (state.lastStatusCode != expected) {
                    throw new AssertionError("Expected HTTP status " + expected + " but got " + state.lastStatusCode);
                }
                yield 0L;
            }
            case "ASSERT_JSON_PATH" -> {
                String path = config.path("jsonPath").asText(step.getLocatorValue());
                String expected = variableResolver.resolveStepInput(step.getInputKey(), step.getInputValue(), ctx);
                Object actual = JsonPath.read(state.lastResponseBody, path);
                String actualStr = actual != null ? String.valueOf(actual) : "null";
                if (expected != null && !expected.isEmpty() && !actualStr.equals(expected)) {
                    throw new AssertionError("JSONPath " + path + " expected '" + expected + "' but was '" + actualStr + "'");
                }
                yield 0L;
            }
            case "ASSERT_RESPONSE_TIME" -> {
                long maxMs = Long.parseLong(variableResolver.resolveStepInput(step.getInputKey(), step.getInputValue(), ctx).trim());
                if (state.lastLatencyMs > maxMs) {
                    throw new AssertionError("API response time " + state.lastLatencyMs + "ms exceeded SLA " + maxMs + "ms");
                }
                yield 0L;
            }
            default -> throw new IllegalArgumentException("Unsupported API action: " + action);
        };
    }

    private long executeHttpRequest(
            TestStepEntity step,
            JsonNode config,
            VariableResolver.ResolutionContext ctx,
            ApiSessionState state
    ) throws Exception {
        String url = variableResolver.resolveStepInput(step.getInputKey(), step.getInputValue(), ctx);
        ssrfGuard.validateUrl(url);

        String method = config.path("method").asText("GET").toUpperCase();
        HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(30));

        if (config.has("headers") && config.get("headers").isObject()) {
            Iterator<Map.Entry<String, JsonNode>> fields = config.get("headers").fields();
            while (fields.hasNext()) {
                var entry = fields.next();
                reqBuilder.header(entry.getKey(), variableResolver.resolveTemplate(entry.getValue().asText(), ctx));
            }
        }

        if (config.has("body") && !config.get("body").isNull()) {
            String rawBody = config.get("body").isTextual()
                    ? config.get("body").asText()
                    : objectMapper.writeValueAsString(config.get("body"));
            String resolvedBody = variableResolver.resolveTemplate(rawBody, ctx);
            reqBuilder.method(method, HttpRequest.BodyPublishers.ofString(resolvedBody));
        } else {
            reqBuilder.method(method, HttpRequest.BodyPublishers.noBody());
        }

        long start = System.currentTimeMillis();
        HttpResponse<String> response = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString());
        long latency = System.currentTimeMillis() - start;

        state.lastStatusCode = response.statusCode();
        state.lastResponseBody = response.body();
        state.lastLatencyMs = latency;

        if (config.has("extractVars") && config.get("extractVars").isObject() && state.lastResponseBody != null) {
            Iterator<Map.Entry<String, JsonNode>> extractFields = config.get("extractVars").fields();
            while (extractFields.hasNext()) {
                var entry = extractFields.next();
                Object extracted = JsonPath.read(state.lastResponseBody, entry.getValue().asText());
                if (extracted != null) {
                    ctx.runtimeVars().put(entry.getKey(), String.valueOf(extracted));
                }
            }
        }
        return latency;
    }

    private JsonNode parseConfig(String json) {
        if (json == null || json.isBlank()) return objectMapper.createObjectNode();
        try {
            return objectMapper.readTree(json);
        } catch (Exception ex) {
            return objectMapper.createObjectNode();
        }
    }
}
