package com.autoqa.studio.unit;

import com.autoqa.studio.execution.orchestrator.VariableResolver;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class VariableResolverTest {

    private final VariableResolver resolver = new VariableResolver(new ObjectMapper());

    @Test
    void resolvesInputKeyEnvSecretsAndRedactsLogs() {
        var ctx = new VariableResolver.ResolutionContext(
                Map.of("BASE_URL", "https://app.example.com"),
                Map.of("API_TOKEN", "tok_live_987654321"),
                Map.of("userEmail", "qa@acme.io"),
                new HashMap<>(Map.of("orderId", "ORD-42"))
        );

        assertThat(resolver.resolveStepInput("userEmail", "fallback", ctx)).isEqualTo("qa@acme.io");
        assertThat(resolver.resolveTemplate("{{env.BASE_URL}}/orders/{{vars.orderId}}", ctx))
                .isEqualTo("https://app.example.com/orders/ORD-42");
        assertThat(resolver.resolveTemplate("Bearer {{secret.API_TOKEN}}", ctx))
                .isEqualTo("Bearer tok_live_987654321");

        String redacted = resolver.redactSecrets("Auth failed with tok_live_987654321 on /login", ctx.secrets());
        assertThat(redacted).doesNotContain("tok_live_987654321").contains("[REDACTED_SECRET]");
    }
}
