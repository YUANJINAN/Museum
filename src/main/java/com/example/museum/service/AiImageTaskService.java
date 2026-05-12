package com.example.museum.service;

import com.example.museum.api.ApiException;
import com.example.museum.dto.CustomAiImageResponse;
import com.example.museum.dto.CustomAiImageTaskResponse;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class AiImageTaskService {
    @FunctionalInterface
    public interface ImageTaskRunner {
        CustomAiImageResponse run() throws Exception;
    }

    private final Map<String, TaskRecord> tasks = new ConcurrentHashMap<>();
    private final ExecutorService executorService;
    private final long retentionMinutes;
    private final long pollAfterMs;

    public AiImageTaskService(@Value("${app.ai.image-task.workers:2}") int workers,
                              @Value("${app.ai.image-task.retention-minutes:30}") long retentionMinutes,
                              @Value("${app.ai.image-task.poll-after-ms:2000}") long pollAfterMs) {
        int poolSize = Math.max(1, workers);
        this.executorService = Executors.newFixedThreadPool(poolSize, runnable -> {
            Thread thread = new Thread(runnable);
            thread.setName("custom-ai-image-task-" + thread.getId());
            thread.setDaemon(true);
            return thread;
        });
        this.retentionMinutes = Math.max(5, retentionMinutes);
        this.pollAfterMs = Math.max(1000, pollAfterMs);
    }

    public CustomAiImageTaskResponse submit(Long userId, ImageTaskRunner runner) {
        if (userId == null) {
            throw new ApiException(401, "Unauthorized");
        }
        cleanupExpiredTasks();
        TaskRecord record = new TaskRecord(generateTaskId(), userId, pollAfterMs);
        tasks.put(record.taskId, record);
        executorService.submit(() -> executeTask(record, runner));
        return toResponse(record);
    }

    public CustomAiImageTaskResponse getTask(Long userId, String taskId) {
        if (userId == null) {
            throw new ApiException(401, "Unauthorized");
        }
        cleanupExpiredTasks();
        TaskRecord record = tasks.get(normalizeTaskId(taskId));
        if (record == null || !userId.equals(record.userId)) {
            throw new ApiException(404, "\u8349\u56fe\u4efb\u52a1\u4e0d\u5b58\u5728");
        }
        return toResponse(record);
    }

    @PreDestroy
    public void shutdown() {
        executorService.shutdownNow();
    }

    private void executeTask(TaskRecord record, ImageTaskRunner runner) {
        record.markRunning();
        try {
            record.markSucceeded(runner.run());
        } catch (ApiException e) {
            record.markFailed(e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            record.markFailed("AI image generation interrupted.");
        } catch (Exception e) {
            record.markFailed("AI image generation failed. Please try again later.");
        }
    }

    private CustomAiImageTaskResponse toResponse(TaskRecord record) {
        CustomAiImageTaskResponse response = new CustomAiImageTaskResponse();
        response.setTaskId(record.taskId);
        response.setStatus(record.status);
        response.setMessage(record.message);
        response.setPollAfterMs(record.pollAfterMs);
        response.setCompleted(record.finishedAt != null);
        response.setResult(record.result);
        response.setSubmittedAt(record.submittedAt);
        response.setStartedAt(record.startedAt);
        response.setFinishedAt(record.finishedAt);
        return response;
    }

    private void cleanupExpiredTasks() {
        LocalDateTime now = LocalDateTime.now();
        tasks.entrySet().removeIf(entry -> entry.getValue().isExpired(now, retentionMinutes));
    }

    private String generateTaskId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private String normalizeTaskId(String taskId) {
        String value = taskId == null ? "" : taskId.trim();
        if (value.isEmpty()) {
            throw new ApiException(400, "taskId required");
        }
        return value;
    }

    private static final class TaskRecord {
        private final String taskId;
        private final Long userId;
        private final long pollAfterMs;
        private final LocalDateTime submittedAt;
        private volatile String status;
        private volatile String message;
        private volatile LocalDateTime startedAt;
        private volatile LocalDateTime finishedAt;
        private volatile CustomAiImageResponse result;

        private TaskRecord(String taskId, Long userId, long pollAfterMs) {
            this.taskId = taskId;
            this.userId = userId;
            this.pollAfterMs = pollAfterMs;
            this.submittedAt = LocalDateTime.now();
            this.status = "PENDING";
            this.message = "AI image task submitted. Generating in background.";
        }

        private void markRunning() {
            this.status = "RUNNING";
            this.startedAt = LocalDateTime.now();
            this.message = "AI image task is running.";
        }

        private void markSucceeded(CustomAiImageResponse result) {
            this.status = "SUCCEEDED";
            this.result = result;
            this.finishedAt = LocalDateTime.now();
            this.message = "AI image generated successfully.";
        }

        private void markFailed(String message) {
            this.status = "FAILED";
            this.finishedAt = LocalDateTime.now();
            this.message = message == null || message.isBlank()
                    ? "AI image generation failed. Please try again later."
                    : message;
        }

        private boolean isExpired(LocalDateTime now, long retentionMinutes) {
            LocalDateTime expiryBase = finishedAt != null ? finishedAt : submittedAt;
            return expiryBase.plusMinutes(retentionMinutes).isBefore(now);
        }
    }
}
