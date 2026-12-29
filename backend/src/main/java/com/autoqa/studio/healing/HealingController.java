package com.autoqa.studio.healing;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/healing")
public class HealingController {

    private final SelfHealingService selfHealingService;

    public HealingController(SelfHealingService selfHealingService) {
        this.selfHealingService = selfHealingService;
    }

    @GetMapping("/events")
    public List<SelfHealingService.HealingEventDto> listEvents(
            @RequestParam String projectId,
            @RequestParam(required = false) String status
    ) {
        return selfHealingService.listEvents(projectId, status);
    }

    @PostMapping("/events/{eventId}/decision")
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public SelfHealingService.HealingEventDto decide(
            @PathVariable String eventId,
            @Valid @RequestBody SelfHealingService.HealingDecisionRequest request
    ) {
        return selfHealingService.decide(eventId, request.decision());
    }
}
