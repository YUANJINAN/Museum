package com.example.museum.service;

import com.example.museum.api.ApiException;
import com.example.museum.dto.CustomAiImageResponse;
import com.example.museum.dto.CustomAiImageTaskResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiImageTaskServiceTest {
    private AiImageTaskService service;

    @AfterEach
    void tearDown() {
        if (service != null) {
            service.shutdown();
        }
    }

    @Test
    void shouldCompleteImageTaskAndReturnResult() throws Exception {
        service = new AiImageTaskService(1, 30, 5);

        CustomAiImageTaskResponse submitted = service.submit(12L, () -> {
            CustomAiImageResponse response = new CustomAiImageResponse();
            response.setImageDataUrl("https://example.com/mock.png");
            response.setModel("z-image-turbo");
            return response;
        });

        CustomAiImageTaskResponse completed = awaitFinishedTask(12L, submitted.getTaskId());
        assertEquals("SUCCEEDED", completed.getStatus());
        assertNotNull(completed.getResult());
        assertEquals("https://example.com/mock.png", completed.getResult().getImageDataUrl());
    }

    @Test
    void shouldExposeFailureMessage() throws Exception {
        service = new AiImageTaskService(1, 30, 5);

        CustomAiImageTaskResponse submitted = service.submit(8L, () -> {
            throw new ApiException(502, "upstream failed");
        });

        CustomAiImageTaskResponse completed = awaitFinishedTask(8L, submitted.getTaskId());
        assertEquals("FAILED", completed.getStatus());
        assertEquals("upstream failed", completed.getMessage());
    }

    @Test
    void shouldHideOtherUsersTasks() {
        service = new AiImageTaskService(1, 30, 5);

        CustomAiImageTaskResponse submitted = service.submit(3L, CustomAiImageResponse::new);

        ApiException ex = assertThrows(ApiException.class, () -> service.getTask(4L, submitted.getTaskId()));
        assertEquals(404, ex.getCode());
    }

    private CustomAiImageTaskResponse awaitFinishedTask(Long userId, String taskId) throws Exception {
        for (int i = 0; i < 100; i++) {
            CustomAiImageTaskResponse response = service.getTask(userId, taskId);
            if (response.isCompleted()) {
                return response;
            }
            Thread.sleep(20L);
        }
        throw new AssertionError("task did not finish in time");
    }
}
