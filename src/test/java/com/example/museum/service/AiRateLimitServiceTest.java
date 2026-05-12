package com.example.museum.service;

import com.example.museum.api.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiRateLimitServiceTest {

    @Test
    void shouldBlockDraftRequestsAfterLimit() {
        AiRateLimitService service = new AiRateLimitService(60, 2, 60, 1);
        Long userId = 42L;

        assertDoesNotThrow(() -> service.acquireDraftPermit(userId));
        assertDoesNotThrow(() -> service.acquireDraftPermit(userId));

        ApiException ex = assertThrows(ApiException.class, () -> service.acquireDraftPermit(userId));
        assertEquals(429, ex.getCode());
    }

    @Test
    void shouldIsolateDraftAndImageLimits() {
        AiRateLimitService service = new AiRateLimitService(60, 1, 60, 2);
        Long userId = 7L;

        assertDoesNotThrow(() -> service.acquireDraftPermit(userId));
        assertThrows(ApiException.class, () -> service.acquireDraftPermit(userId));

        assertDoesNotThrow(() -> service.acquireImagePermit(userId));
        assertDoesNotThrow(() -> service.acquireImagePermit(userId));
        ApiException ex = assertThrows(ApiException.class, () -> service.acquireImagePermit(userId));
        assertEquals(429, ex.getCode());
    }
}
