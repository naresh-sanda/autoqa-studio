package com.autoqa.studio.rules;

import com.autoqa.studio.common.TenantContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.constraints.NotBlank;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class RuleResolutionService {

    private static final Set<String> VALID_SCOPES = Set.of("WORKSPACE", "PROJECT", "SUITE", "CASE");
    private static final Set<String> VALID_TYPES = Set.of("AI_INSTRUCTION", "EXECUTABLE_GUARDRAIL");

    public record TestingRuleDto(
            String id,
            String scopeLevel,
            String scopeId,
            String ruleKey,
            String name,
            String ruleType,
            String instructionText,
            String ruleConfigJson,
            int priority,
            boolean enabled,
            Instant updatedAt
    ) {}

    public record SaveRuleRequest(
            @NotBlank String scopeLevel,
            String scopeId,
            @NotBlank String ruleKey,
            @NotBlank String name,
            @NotBlank String ruleType,
            String instructionText,
            String ruleConfigJson,
            Integer priority,
            Boolean enabled
    ) {}

    public record RulePackDto(
            String id,
            String code,
            String name,
            String description,
            String category,
            String rulesJson,
            boolean systemPack
    ) {}

    public record ApplyRulePackRequest(
            @NotBlank String scopeLevel,
            String scopeId
    ) {}

    public record EffectiveRuleSetDto(
            List<TestingRuleDto> aiInstructions,
            List<TestingRuleDto> executableGuardrails,
            String aiRulesFingerprint
    ) {}

    private final TestingRuleRepository ruleRepository;
    private final RulePackRepository rulePackRepository;
    private final ObjectMapper objectMapper;

    public RuleResolutionService(
            TestingRuleRepository ruleRepository,
            RulePackRepository rulePackRepository,
            ObjectMapper objectMapper
    ) {
        this.ruleRepository = ruleRepository;
        this.rulePackRepository = rulePackRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<TestingRuleDto> listRules(String scopeLevel, String scopeId) {
        String tenantId = TenantContext.requireTenantId();
        List<TestingRuleEntity> entities;
        if (scopeLevel != null && !scopeLevel.isBlank()) {
            String normalizedScope = normalizeScope(scopeLevel);
            String resolvedScopeId = resolveScopeId(normalizedScope, scopeId, tenantId);
            entities = ruleRepository.findByTenantIdAndScopeLevelAndScopeIdOrderByPriorityAsc(
                    tenantId, normalizedScope, resolvedScopeId
            );
        } else {
            entities = ruleRepository.findByTenantIdOrderByScopeLevelAscPriorityAsc(tenantId);
        }
        return entities.stream().map(RuleResolutionService::toDto).toList();
    }

    @Transactional
    public TestingRuleDto upsertRule(SaveRuleRequest req) {
        String tenantId = TenantContext.requireTenantId();
        String scopeLevel = normalizeScope(req.scopeLevel());
        String scopeId = resolveScopeId(scopeLevel, req.scopeId(), tenantId);
        String ruleType = normalizeRuleType(req.ruleType());
        String ruleKey = req.ruleKey().trim().toLowerCase();

        TestingRuleEntity entity = ruleRepository
                .findByTenantIdAndScopeLevelAndScopeIdAndRuleKey(tenantId, scopeLevel, scopeId, ruleKey)
                .orElseGet(() -> {
                    TestingRuleEntity created = new TestingRuleEntity();
                    created.setTenantId(tenantId);
                    created.setScopeLevel(scopeLevel);
                    created.setScopeId(scopeId);
                    created.setRuleKey(ruleKey);
                    return created;
                });

        entity.setName(req.name().trim());
        entity.setRuleType(ruleType);
        entity.setInstructionText(req.instructionText());
        entity.setRuleConfigJson(req.ruleConfigJson());
        entity.setPriority(req.priority() != null ? req.priority() : 100);
        entity.setEnabled(req.enabled() == null || req.enabled());
        return toDto(ruleRepository.save(entity));
    }

    @Transactional
    public void deleteRule(String ruleId) {
        String tenantId = TenantContext.requireTenantId();
        TestingRuleEntity entity = ruleRepository.findByIdAndTenantId(ruleId, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Testing rule not found: " + ruleId));
        ruleRepository.delete(entity);
    }

    @Transactional(readOnly = true)
    public List<RulePackDto> listRulePacks() {
        String tenantId = TenantContext.requireTenantId();
        return rulePackRepository.findBySystemPackTrueOrTenantIdOrderByNameAsc(tenantId).stream()
                .map(p -> new RulePackDto(
                        p.getId(), p.getCode(), p.getName(), p.getDescription(),
                        p.getCategory(), p.getRulesJson(), p.isSystemPack()
                ))
                .toList();
    }

    @Transactional
    public List<TestingRuleDto> applyRulePack(String code, ApplyRulePackRequest req) {
        RulePackEntity pack = rulePackRepository.findByCode(code.trim().toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException("Rule pack not found: " + code));

        List<TestingRuleDto> applied = new ArrayList<>();
        try {
            JsonNode array = objectMapper.readTree(pack.getRulesJson());
            if (array.isArray()) {
                int priority = 50;
                for (JsonNode node : array) {
                    String ruleConfig = node.has("ruleConfig") && !node.get("ruleConfig").isNull()
                            ? objectMapper.writeValueAsString(node.get("ruleConfig"))
                            : null;
                    applied.add(upsertRule(new SaveRuleRequest(
                            req.scopeLevel(),
                            req.scopeId(),
                            node.path("ruleKey").asText(),
                            node.path("name").asText(),
                            node.path("ruleType").asText(),
                            node.has("instructionText") ? node.get("instructionText").asText(null) : null,
                            ruleConfig,
                            priority += 10,
                            true
                    )));
                }
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse rule pack JSON for " + code, ex);
        }
        return applied;
    }

    @Transactional(readOnly = true)
    public EffectiveRuleSetDto resolveEffectiveRules(String projectId, String suiteId, String caseId) {
        String tenantId = TenantContext.requireTenantId();
        List<TestingRuleEntity> workspaceRules = ruleRepository
                .findByTenantIdAndScopeLevelAndScopeIdOrderByPriorityAsc(tenantId, "WORKSPACE", tenantId);
        List<TestingRuleEntity> projectRules = projectId == null || projectId.isBlank()
                ? List.of()
                : ruleRepository.findByTenantIdAndScopeLevelAndScopeIdOrderByPriorityAsc(tenantId, "PROJECT", projectId);
        List<TestingRuleEntity> suiteRules = suiteId == null || suiteId.isBlank()
                ? List.of()
                : ruleRepository.findByTenantIdAndScopeLevelAndScopeIdOrderByPriorityAsc(tenantId, "SUITE", suiteId);
        List<TestingRuleEntity> caseRules = caseId == null || caseId.isBlank()
                ? List.of()
                : ruleRepository.findByTenantIdAndScopeLevelAndScopeIdOrderByPriorityAsc(tenantId, "CASE", caseId);

        return mergeTiers(workspaceRules, projectRules, suiteRules, caseRules);
    }

    public EffectiveRuleSetDto mergeTiers(
            List<TestingRuleEntity> workspaceRules,
            List<TestingRuleEntity> projectRules,
            List<TestingRuleEntity> suiteRules,
            List<TestingRuleEntity> caseRules
    ) {
        Map<String, TestingRuleEntity> mergedByKey = new LinkedHashMap<>();
        for (List<TestingRuleEntity> tier : List.of(workspaceRules, projectRules, suiteRules, caseRules)) {
            for (TestingRuleEntity rule : tier) {
                mergedByKey.put(rule.getRuleKey(), rule);
            }
        }

        List<TestingRuleDto> activeRules = mergedByKey.values().stream()
                .filter(TestingRuleEntity::isEnabled)
                .sorted(Comparator.comparingInt(TestingRuleEntity::getPriority).thenComparing(TestingRuleEntity::getRuleKey))
                .map(RuleResolutionService::toDto)
                .toList();

        List<TestingRuleDto> aiInstructions = activeRules.stream()
                .filter(r -> "AI_INSTRUCTION".equals(r.ruleType()))
                .toList();

        List<TestingRuleDto> executableGuardrails = activeRules.stream()
                .filter(r -> "EXECUTABLE_GUARDRAIL".equals(r.ruleType()))
                .toList();

        return new EffectiveRuleSetDto(aiInstructions, executableGuardrails, computeFingerprint(aiInstructions));
    }

    private static String computeFingerprint(List<TestingRuleDto> aiInstructions) {
        StringBuilder sb = new StringBuilder();
        for (TestingRuleDto r : aiInstructions) {
            sb.append(r.ruleKey()).append('=').append(r.instructionText() != null ? r.instructionText() : "").append('\n');
        }
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private static String normalizeScope(String scope) {
        String s = scope.trim().toUpperCase();
        if (!VALID_SCOPES.contains(s)) {
            throw new IllegalArgumentException("Invalid scopeLevel: " + scope + ". Expected one of " + VALID_SCOPES);
        }
        return s;
    }

    private static String normalizeRuleType(String type) {
        String t = type.trim().toUpperCase();
        if (!VALID_TYPES.contains(t)) {
            throw new IllegalArgumentException("Invalid ruleType: " + type + ". Expected one of " + VALID_TYPES);
        }
        return t;
    }

    private static String resolveScopeId(String scopeLevel, String scopeId, String tenantId) {
        if ("WORKSPACE".equals(scopeLevel)) {
            return tenantId;
        }
        if (scopeId == null || scopeId.isBlank()) {
            throw new IllegalArgumentException("scopeId is required for scopeLevel " + scopeLevel);
        }
        return scopeId.trim();
    }

    private static TestingRuleDto toDto(TestingRuleEntity e) {
        return new TestingRuleDto(
                e.getId(), e.getScopeLevel(), e.getScopeId(), e.getRuleKey(),
                e.getName(), e.getRuleType(), e.getInstructionText(), e.getRuleConfigJson(),
                e.getPriority(), e.isEnabled(), e.getUpdatedAt()
        );
    }
}
