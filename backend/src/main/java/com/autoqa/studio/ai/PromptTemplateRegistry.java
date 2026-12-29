package com.autoqa.studio.ai;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class PromptTemplateRegistry {

    private final Map<String, String> cache = new ConcurrentHashMap<>();

    public String getSystemPrompt(String promptKey) {
        return cache.computeIfAbsent(promptKey, key -> {
            try {
                ClassPathResource resource = new ClassPathResource("prompts/" + key + ".txt");
                return resource.getContentAsString(StandardCharsets.UTF_8);
            } catch (IOException ex) {
                throw new IllegalStateException("Prompt template not found: " + key, ex);
            }
        });
    }
}
