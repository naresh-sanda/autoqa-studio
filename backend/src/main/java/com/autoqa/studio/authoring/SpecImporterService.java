package com.autoqa.studio.authoring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Service
public class SpecImporterService {

    public record ImportResultDto(String suiteId, String suiteName, int casesCreated) {}

    private final AuthoringService authoringService;
    private final ObjectMapper objectMapper;

    public SpecImporterService(AuthoringService authoringService, ObjectMapper objectMapper) {
        this.authoringService = authoringService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ImportResultDto importOpenApiJson(String projectId, String suiteName, String openApiJson) {
        try {
            JsonNode root = objectMapper.readTree(openApiJson);
            String title = (suiteName != null && !suiteName.isBlank())
                    ? suiteName
                    : root.path("info").path("title").asText("Imported OpenAPI Suite");

            var suite = authoringService.createSuite(projectId, new AuthoringService.SaveSuiteRequest(
                    title, "Imported from OpenAPI 3.x specification", "[\"api\",\"openapi\"]"
            ));

            int count = 0;
            JsonNode paths = root.path("paths");
            if (paths.isObject()) {
                Iterator<Map.Entry<String, JsonNode>> pathIt = paths.fields();
                while (pathIt.hasNext()) {
                    var pathEntry = pathIt.next();
                    String path = pathEntry.getKey();
                    Iterator<Map.Entry<String, JsonNode>> methodIt = pathEntry.getValue().fields();
                    while (methodIt.hasNext()) {
                        var mEntry = methodIt.next();
                        String method = mEntry.getKey().toUpperCase();
                        if (!List.of("GET", "POST", "PUT", "PATCH", "DELETE").contains(method)) continue;

                        String summary = mEntry.getValue().path("summary").asText(method + " " + path);
                        var testCase = authoringService.createCase(suite.id(), new AuthoringService.SaveTestCaseRequest(
                                summary, "Auto-generated from OpenAPI path " + path, null, null, "API", "P1", "ACTIVE", "[\"api\"]"
                        ));

                        List<AuthoringService.SaveStepItem> steps = new ArrayList<>();
                        steps.add(new AuthoringService.SaveStepItem(
                                "API_REQUEST", "Send " + method + " " + path, null, null, null,
                                "{{env.API_BASE_URL}}" + path, "{\"method\":\"" + method + "\"}", false
                        ));
                        steps.add(new AuthoringService.SaveStepItem(
                                "ASSERT_STATUS", "Verify HTTP 200 OK", null, null, null, "200", "{}", false
                        ));
                        authoringService.replaceSteps(testCase.id(), new AuthoringService.ReplaceStepsRequest(steps));
                        count++;
                    }
                }
            }
            return new ImportResultDto(suite.id(), suite.name(), count);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Failed to parse OpenAPI JSON: " + ex.getMessage(), ex);
        }
    }
}
