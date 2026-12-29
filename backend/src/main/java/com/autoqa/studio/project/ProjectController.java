package com.autoqa.studio.project;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public List<ProjectService.ProjectDto> listProjects() {
        return projectService.listProjects();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public ProjectService.ProjectDto createProject(@Valid @RequestBody ProjectService.SaveProjectRequest request) {
        return projectService.createProject(request);
    }

    @PutMapping("/{projectId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public ProjectService.ProjectDto updateProject(
            @PathVariable String projectId,
            @Valid @RequestBody ProjectService.SaveProjectRequest request
    ) {
        return projectService.updateProject(projectId, request);
    }

    @DeleteMapping("/{projectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteProject(@PathVariable String projectId) {
        projectService.deleteProject(projectId);
    }

    @GetMapping("/{projectId}/environments")
    public List<ProjectService.EnvironmentDto> listEnvironments(@PathVariable String projectId) {
        return projectService.listEnvironments(projectId);
    }

    @PostMapping("/{projectId}/environments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public ProjectService.EnvironmentDto createEnvironment(
            @PathVariable String projectId,
            @Valid @RequestBody ProjectService.SaveEnvironmentRequest request
    ) {
        return projectService.createEnvironment(projectId, request);
    }

    @DeleteMapping("/{projectId}/environments/{envId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public void deleteEnvironment(@PathVariable String projectId, @PathVariable String envId) {
        projectService.deleteEnvironment(projectId, envId);
    }

    @GetMapping("/{projectId}/secrets")
    public List<ProjectService.SecretMetadataDto> listSecrets(@PathVariable String projectId) {
        return projectService.listSecrets(projectId);
    }

    @PostMapping("/{projectId}/secrets")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public ProjectService.SecretMetadataDto upsertSecret(
            @PathVariable String projectId,
            @Valid @RequestBody ProjectService.SaveSecretRequest request
    ) {
        return projectService.upsertSecret(projectId, request);
    }

    @DeleteMapping("/{projectId}/secrets/{secretId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public void deleteSecret(@PathVariable String projectId, @PathVariable String secretId) {
        projectService.deleteSecret(projectId, secretId);
    }
}
