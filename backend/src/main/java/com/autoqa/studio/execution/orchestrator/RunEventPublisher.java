package com.autoqa.studio.execution.orchestrator;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class RunEventPublisher {

    public record RunEvent(
            String runId,
            String eventType,
            String testCaseId,
            Integer stepOrder,
            String status,
            String message,
            String timestamp
    ) {}

    private final Map<String, List<SseEmitter>> emittersByRun = new ConcurrentHashMap<>();

    public SseEmitter subscribe(String runId) {
        SseEmitter emitter = new SseEmitter(15 * 60 * 1000L);
        emittersByRun.computeIfAbsent(runId, k -> new CopyOnWriteArrayList<>()).add(emitter);

        Runnable cleanup = () -> remove(runId, emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(ex -> cleanup.run());
        return emitter;
    }

    public void publish(String runId, String eventType, String testCaseId, Integer stepOrder, String status, String message) {
        List<SseEmitter> emitters = emittersByRun.get(runId);
        if (emitters == null || emitters.isEmpty()) return;

        RunEvent payload = new RunEvent(runId, eventType, testCaseId, stepOrder, status, message, Instant.now().toString());
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name(eventType).data(payload));
            } catch (IOException ex) {
                remove(runId, emitter);
            }
        }

        if ("RUN_COMPLETED".equals(eventType)) {
            for (SseEmitter emitter : emitters) {
                try {
                    emitter.complete();
                } catch (Exception ignored) {}
            }
            emittersByRun.remove(runId);
        }
    }

    private void remove(String runId, SseEmitter emitter) {
        List<SseEmitter> list = emittersByRun.get(runId);
        if (list != null) {
            list.remove(emitter);
            if (list.isEmpty()) {
                emittersByRun.remove(runId);
            }
        }
    }
}
