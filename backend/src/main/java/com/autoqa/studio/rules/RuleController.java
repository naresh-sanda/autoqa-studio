package com.autoqa.studio.rules;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class RuleController {

    private final RuleResolutionService ruleResolutionService;

    public RuleController(RuleResolutionService ruleResolutionService) {
        this.ruleResolutionService = ruleResolutionService;
    }

    @GetMapping("/rules")
    public List<RuleResolutionService.TestingRuleDto> listRules(
            @RequestParam(required = false) String scopeLevel,
            @RequestParam(required = false) String scopeId
    ) {
        return ruleResolutionService.listRules(scopeLevel, scopeId);
    }

    @PostMapping("/rules")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public RuleResolutionService.TestingRuleDto upsertRule(
            @Valid @RequestBody RuleResolutionService.SaveRuleRequest request
    ) {
        return ruleResolutionService.upsertRule(request);
    }

    @DeleteMapping("/rules/{ruleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public void deleteRule(@PathVariable String ruleId) {
        ruleResolutionService.deleteRule(ruleId);
    }

    @GetMapping("/rules/effective")
    public RuleResolutionService.EffectiveRuleSetDto resolveEffectiveRules(
            @RequestParam(required = false) String projectId,
            @RequestParam(required = false) String suiteId,
            @RequestParam(required = false) String caseId
    ) {
        return ruleResolutionService.resolveEffectiveRules(projectId, suiteId, caseId);
    }

    @GetMapping("/rule-packs")
    public List<RuleResolutionService.RulePackDto> listRulePacks() {
        return ruleResolutionService.listRulePacks();
    }

    @PostMapping("/rule-packs/{code}/apply")
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public List<RuleResolutionService.TestingRuleDto> applyRulePack(
            @PathVariable String code,
            @Valid @RequestBody RuleResolutionService.ApplyRulePackRequest request
    ) {
        return ruleResolutionService.applyRulePack(code, request);
    }
}
