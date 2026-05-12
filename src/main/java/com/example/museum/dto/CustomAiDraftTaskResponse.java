package com.example.museum.dto;

import java.time.LocalDateTime;

public class CustomAiDraftTaskResponse {
    private String taskId;
    private String status;
    private String message;
    private Long pollAfterMs;
    private boolean completed;
    private CustomAiDraftResponse result;
    private LocalDateTime submittedAt;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Long getPollAfterMs() {
        return pollAfterMs;
    }

    public void setPollAfterMs(Long pollAfterMs) {
        this.pollAfterMs = pollAfterMs;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }

    public CustomAiDraftResponse getResult() {
        return result;
    }

    public void setResult(CustomAiDraftResponse result) {
        this.result = result;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(LocalDateTime finishedAt) {
        this.finishedAt = finishedAt;
    }
}
