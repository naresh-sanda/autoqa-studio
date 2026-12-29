package com.autoqa.studio.identity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    public record HealthResponse(String status, String service, String timestamp) {}

    @GetMapping
    public HealthResponse health() {
        return new HealthResponse("UP", "autoqa-studio-backend", Instant.now().toString());
    }
}
