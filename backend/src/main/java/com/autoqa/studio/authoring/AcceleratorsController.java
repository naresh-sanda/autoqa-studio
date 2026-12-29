package com.autoqa.studio.authoring;

import com.autoqa.studio.common.TenantContext;
import com.autoqa.studio.execution.orchestrator.TestRunOrchestrator;
import com.autoqa.studio.project.ProjectService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class AcceleratorsController {

    public record SaveDatasetRequest(@NotBlank String name, String description, @NotBlank String rowsJson) {}
    public record DatasetDto(String id, String projectId, String name, String description, String rowsJson, int rowCount) {}
    public record OpenApiImportRequest(String suiteName, @NotBlank String openApiJson) {}
    public record MatrixRunRequest(
            @NotBlank String projectId,
            @NotBlank String suiteId,
            @NotBlank String environmentId,
            @NotEmpty List<String> browsers
    ) {}

    private final ProjectService projectService;
    private final TestDatasetRepository datasetRepository;
    private final SpecImporterService specImporterService;
    private final TestRunOrchestrator orchestrator;
    private final ObjectMapper objectMapper;

    public AcceleratorsController(
            ProjectService projectService,
            TestDatasetRepository datasetRepository,
            SpecImporterService specImporterService,
            TestRunOrchestrator orchestrator,
            ObjectMapper objectMapper
    ) {
        this.projectService = projectService;
        this.datasetRepository = datasetRepository;
        this.specImporterService = specImporterService;
        this.orchestrator = orchestrator;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/projects/{projectId}/datasets")
    public List<DatasetDto> listDatasets(@PathVariable String projectId) {
        projectService.requireProject(projectId);
        return datasetRepository.findByProjectIdAndTenantIdOrderByCreatedAtDesc(projectId, TenantContext.requireTenantId())
                .stream()
                .map(d -> new DatasetDto(d.getId(), d.getProjectId(), d.getName(), d.getDescription(), d.getRowsJson(), d.getRowCount()))
                .toList();
    }

    @PostMapping("/projects/{projectId}/datasets")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public DatasetDto createDataset(@PathVariable String projectId, @Valid @RequestBody SaveDatasetRequest req) {
        projectService.requireProject(projectId);
        int rowCount;
        try {
            JsonNode arr = objectMapper.readTree(req.rowsJson());
            if (!arr.isArray()) throw new IllegalArgumentException("rowsJson must be a JSON array of row objects");
            rowCount = arr.size();
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid JSON in rowsJson");
        }

        TestDatasetEntity entity = new TestDatasetEntity();
        entity.setTenantId(TenantContext.requireTenantId());
        entity.setProjectId(projectId);
        entity.setName(req.name().trim());
        entity.setDescription(req.description());
        entity.setRowsJson(req.rowsJson());
        entity.setRowCount(rowCount);
        TestDatasetEntity saved = datasetRepository.save(entity);
        return new DatasetDto(saved.getId(), saved.getProjectId(), saved.getName(), saved.getDescription(), saved.getRowsJson(), saved.getRowCount());
    }

    @PostMapping("/projects/{projectId}/import/openapi")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public SpecImporterService.ImportResultDto importOpenApi(
            @PathVariable String projectId,
            @Valid @RequestBody OpenApiImportRequest req
    ) {
        return specImporterService.importOpenApiJson(projectId, req.suiteName(), req.openApiJson());
    }

    @PostMapping("/runs/matrix")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public List<TestRunOrchestrator.TestRunDto> triggerMatrixRun(@Valid @RequestBody MatrixRunRequest req) {
        List<TestRunOrchestrator.TestRunDto> triggered = new ArrayList<>();
        for (String browser : req.browsers()) {
            triggered.add(orchestrator.triggerRun(new TestRunOrchestrator.TriggerRunRequest(
                    req.projectId(), req.suiteId(), null, req.environmentId(),
                    browser, true, null, "MATRIX", null
            )));
        }
        return triggered;
    }
}
