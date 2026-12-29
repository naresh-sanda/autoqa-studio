package com.autoqa.studio.authoring;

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
@RequestMapping("/api/v1")
public class AuthoringController {

    private final AuthoringService authoringService;

    public AuthoringController(AuthoringService authoringService) {
        this.authoringService = authoringService;
    }

    @GetMapping("/projects/{projectId}/suites")
    public List<AuthoringService.TestSuiteDto> listSuites(@PathVariable String projectId) {
        return authoringService.listSuites(projectId);
    }

    @PostMapping("/projects/{projectId}/suites")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public AuthoringService.TestSuiteDto createSuite(
            @PathVariable String projectId,
            @Valid @RequestBody AuthoringService.SaveSuiteRequest request
    ) {
        return authoringService.createSuite(projectId, request);
    }

    @DeleteMapping("/suites/{suiteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public void deleteSuite(@PathVariable String suiteId) {
        authoringService.deleteSuite(suiteId);
    }

    @GetMapping("/suites/{suiteId}/cases")
    public List<AuthoringService.TestCaseDto> listCases(@PathVariable String suiteId) {
        return authoringService.listCases(suiteId);
    }

    @PostMapping("/suites/{suiteId}/cases")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public AuthoringService.TestCaseDto createCase(
            @PathVariable String suiteId,
            @Valid @RequestBody AuthoringService.SaveTestCaseRequest request
    ) {
        return authoringService.createCase(suiteId, request);
    }

    @PutMapping("/cases/{caseId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public AuthoringService.TestCaseDto updateCase(
            @PathVariable String caseId,
            @Valid @RequestBody AuthoringService.SaveTestCaseRequest request
    ) {
        return authoringService.updateCase(caseId, request);
    }

    @DeleteMapping("/cases/{caseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public void deleteCase(@PathVariable String caseId) {
        authoringService.deleteCase(caseId);
    }

    @GetMapping("/cases/{caseId}/steps")
    public List<AuthoringService.TestStepDto> listSteps(@PathVariable String caseId) {
        return authoringService.listSteps(caseId);
    }

    @PutMapping("/cases/{caseId}/steps")
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public List<AuthoringService.TestStepDto> replaceSteps(
            @PathVariable String caseId,
            @Valid @RequestBody AuthoringService.ReplaceStepsRequest request
    ) {
        return authoringService.replaceSteps(caseId, request);
    }
}
