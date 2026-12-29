package com.autoqa.studio.authoring;

import com.autoqa.studio.common.TenantContext;
import com.autoqa.studio.project.ProjectService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class AuthoringService {

    public record TestSuiteDto(
            String id,
            String projectId,
            String name,
            String description,
            String tagsJson,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record SaveSuiteRequest(
            @NotBlank String name,
            String description,
            String tagsJson
    ) {}

    public record TestCaseDto(
            String id,
            String suiteId,
            String title,
            String description,
            String naturalLangPrompt,
            String inputPayloadJson,
            boolean hasCachedActionPlan,
            String planCacheHash,
            String testType,
            String priority,
            String status,
            String tagsJson,
            int version,
            Instant updatedAt
    ) {}

    public record SaveTestCaseRequest(
            @NotBlank String title,
            String description,
            String naturalLangPrompt,
            String inputPayloadJson,
            String testType,
            String priority,
            String status,
            String tagsJson
    ) {}

    public record TestStepDto(
            String id,
            String testCaseId,
            int stepOrder,
            String actionType,
            String intentDescription,
            String locatorStrategy,
            String locatorValue,
            String inputKey,
            String inputValue,
            String configJson,
            boolean continueOnFailure
    ) {}

    public record SaveStepItem(
            @NotBlank String actionType,
            @NotBlank String intentDescription,
            String locatorStrategy,
            String locatorValue,
            String inputKey,
            String inputValue,
            String configJson,
            Boolean continueOnFailure
    ) {}

    public record ReplaceStepsRequest(
            @NotNull @Valid List<SaveStepItem> steps
    ) {}

    private final ProjectService projectService;
    private final TestSuiteRepository suiteRepository;
    private final TestCaseRepository caseRepository;
    private final TestStepRepository stepRepository;

    public AuthoringService(
            ProjectService projectService,
            TestSuiteRepository suiteRepository,
            TestCaseRepository caseRepository,
            TestStepRepository stepRepository
    ) {
        this.projectService = projectService;
        this.suiteRepository = suiteRepository;
        this.caseRepository = caseRepository;
        this.stepRepository = stepRepository;
    }

    @Transactional(readOnly = true)
    public List<TestSuiteDto> listSuites(String projectId) {
        projectService.requireProject(projectId);
        return suiteRepository
                .findByProjectIdAndTenantIdOrderByCreatedAtDesc(projectId, TenantContext.requireTenantId())
                .stream().map(AuthoringService::toDto).toList();
    }

    @Transactional
    public TestSuiteDto createSuite(String projectId, SaveSuiteRequest req) {
        projectService.requireProject(projectId);
        TestSuiteEntity entity = new TestSuiteEntity();
        entity.setTenantId(TenantContext.requireTenantId());
        entity.setProjectId(projectId);
        entity.setName(req.name().trim());
        entity.setDescription(req.description());
        entity.setTagsJson(req.tagsJson());
        entity.setCreatedBy(TenantContext.requireUserId());
        return toDto(suiteRepository.save(entity));
    }

    @Transactional
    public void deleteSuite(String suiteId) {
        TestSuiteEntity suite = requireSuite(suiteId);
        suiteRepository.delete(suite);
    }

    @Transactional(readOnly = true)
    public List<TestCaseDto> listCases(String suiteId) {
        requireSuite(suiteId);
        return caseRepository
                .findBySuiteIdAndTenantIdOrderByCreatedAtDesc(suiteId, TenantContext.requireTenantId())
                .stream().map(AuthoringService::toDto).toList();
    }

    @Transactional
    public TestCaseDto createCase(String suiteId, SaveTestCaseRequest req) {
        requireSuite(suiteId);
        TestCaseEntity entity = new TestCaseEntity();
        entity.setTenantId(TenantContext.requireTenantId());
        entity.setSuiteId(suiteId);
        applyCaseFields(entity, req, false);
        return toDto(caseRepository.save(entity));
    }

    @Transactional
    public TestCaseDto updateCase(String caseId, SaveTestCaseRequest req) {
        TestCaseEntity entity = requireCase(caseId);
        boolean promptChanged = !Objects.equals(entity.getNaturalLangPrompt(), req.naturalLangPrompt());
        applyCaseFields(entity, req, promptChanged);
        entity.setVersion(entity.getVersion() + 1);
        return toDto(caseRepository.save(entity));
    }

    @Transactional
    public void deleteCase(String caseId) {
        TestCaseEntity entity = requireCase(caseId);
        caseRepository.delete(entity);
    }

    @Transactional(readOnly = true)
    public List<TestStepDto> listSteps(String caseId) {
        requireCase(caseId);
        return stepRepository.findByTestCaseIdOrderByStepOrderAsc(caseId)
                .stream().map(AuthoringService::toDto).toList();
    }

    @Transactional
    public List<TestStepDto> replaceSteps(String caseId, ReplaceStepsRequest req) {
        TestCaseEntity testCase = requireCase(caseId);
        stepRepository.deleteByTestCaseId(caseId);
        stepRepository.flush();

        List<TestStepEntity> toSave = new ArrayList<>();
        int order = 1;
        for (SaveStepItem item : req.steps()) {
            TestStepEntity step = new TestStepEntity();
            step.setTestCaseId(caseId);
            step.setStepOrder(order++);
            step.setActionType(item.actionType().trim().toUpperCase());
            step.setIntentDescription(item.intentDescription().trim());
            step.setLocatorStrategy(item.locatorStrategy() != null && !item.locatorStrategy().isBlank()
                    ? item.locatorStrategy().trim().toUpperCase() : null);
            step.setLocatorValue(item.locatorValue());
            step.setInputKey(item.inputKey() != null && !item.inputKey().isBlank() ? item.inputKey().trim() : null);
            step.setInputValue(item.inputValue());
            step.setConfigJson(item.configJson());
            step.setContinueOnFailure(Boolean.TRUE.equals(item.continueOnFailure()));
            toSave.add(step);
        }

        List<TestStepEntity> saved = stepRepository.saveAll(toSave);
        testCase.setVersion(testCase.getVersion() + 1);
        caseRepository.save(testCase);
        return saved.stream().map(AuthoringService::toDto).toList();
    }

    private TestSuiteEntity requireSuite(String suiteId) {
        return suiteRepository.findByIdAndTenantId(suiteId, TenantContext.requireTenantId())
                .orElseThrow(() -> new IllegalArgumentException("Test suite not found: " + suiteId));
    }

    private TestCaseEntity requireCase(String caseId) {
        return caseRepository.findByIdAndTenantId(caseId, TenantContext.requireTenantId())
                .orElseThrow(() -> new IllegalArgumentException("Test case not found: " + caseId));
    }

    private static void applyCaseFields(TestCaseEntity e, SaveTestCaseRequest req, boolean invalidateCache) {
        e.setTitle(req.title().trim());
        e.setDescription(req.description());
        e.setNaturalLangPrompt(req.naturalLangPrompt());
        e.setInputPayloadJson(req.inputPayloadJson());
        if (req.testType() != null && !req.testType().isBlank()) {
            e.setTestType(req.testType().trim().toUpperCase());
        }
        if (req.priority() != null && !req.priority().isBlank()) {
            e.setPriority(req.priority().trim().toUpperCase());
        }
        if (req.status() != null && !req.status().isBlank()) {
            e.setStatus(req.status().trim().toUpperCase());
        }
        e.setTagsJson(req.tagsJson());
        if (invalidateCache) {
            e.setCachedActionPlanJson(null);
            e.setPlanCacheHash(null);
        }
    }

    private static TestSuiteDto toDto(TestSuiteEntity e) {
        return new TestSuiteDto(
                e.getId(), e.getProjectId(), e.getName(), e.getDescription(),
                e.getTagsJson(), e.getCreatedAt(), e.getUpdatedAt()
        );
    }

    private static TestCaseDto toDto(TestCaseEntity e) {
        boolean hasCache = e.getCachedActionPlanJson() != null && !e.getCachedActionPlanJson().isBlank();
        return new TestCaseDto(
                e.getId(), e.getSuiteId(), e.getTitle(), e.getDescription(),
                e.getNaturalLangPrompt(), e.getInputPayloadJson(), hasCache,
                e.getPlanCacheHash(), e.getTestType(), e.getPriority(), e.getStatus(),
                e.getTagsJson(), e.getVersion(), e.getUpdatedAt()
        );
    }

    private static TestStepDto toDto(TestStepEntity e) {
        return new TestStepDto(
                e.getId(), e.getTestCaseId(), e.getStepOrder(), e.getActionType(),
                e.getIntentDescription(), e.getLocatorStrategy(), e.getLocatorValue(),
                e.getInputKey(), e.getInputValue(), e.getConfigJson(), e.isContinueOnFailure()
        );
    }
}
