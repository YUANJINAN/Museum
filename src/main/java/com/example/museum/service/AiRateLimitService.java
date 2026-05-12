package com.example.museum.service;

import com.example.museum.api.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AiRateLimitService {
    private final long draftWindowMillis;
    private final int draftMaxRequests;
    private final long imageWindowMillis;
    private final int imageMaxRequests;
    private final ConcurrentHashMap<String, WindowRecord> records = new ConcurrentHashMap<>();

    public AiRateLimitService(
            @Value("${app.ai.rate-limit.draft.window-seconds:300}") long draftWindowSeconds,
            @Value("${app.ai.rate-limit.draft.max-requests:6}") int draftMaxRequests,
            @Value("${app.ai.rate-limit.image.window-seconds:600}") long imageWindowSeconds,
            @Value("${app.ai.rate-limit.image.max-requests:3}") int imageMaxRequests
    ) {
        this.draftWindowMillis = Math.max(1_000L, draftWindowSeconds * 1000L);
        this.draftMaxRequests = Math.max(1, draftMaxRequests);
        this.imageWindowMillis = Math.max(1_000L, imageWindowSeconds * 1000L);
        this.imageMaxRequests = Math.max(1, imageMaxRequests);
    }

    public void acquireDraftPermit(Long userId) {
        acquirePermit(userId, "draft", draftWindowMillis, draftMaxRequests, "AI 文案");
    }

    public void acquireImagePermit(Long userId) {
        acquirePermit(userId, "image", imageWindowMillis, imageMaxRequests, "AI 草图");
    }

    @Scheduled(fixedDelayString = "${app.ai.rate-limit.cleanup-ms:300000}")
    public void cleanup() {
        long now = System.currentTimeMillis();
        long ttl = Math.max(draftWindowMillis, imageWindowMillis) * 2;
        Iterator<Map.Entry<String, WindowRecord>> iterator = records.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, WindowRecord> entry = iterator.next();
            WindowRecord record = entry.getValue();
            if (record == null) {
                iterator.remove();
                continue;
            }
            if ((now - record.lastTouchedMillis) > ttl) {
                iterator.remove();
            }
        }
    }

    private void acquirePermit(Long userId, String channel, long windowMillis, int maxRequests, String actionLabel) {
        if (userId == null) {
            throw new ApiException(401, "Unauthorized");
        }

        String key = channel + ":" + userId;
        long now = System.currentTimeMillis();
        Decision decision = new Decision();

        records.compute(key, (k, existing) -> {
            WindowRecord record = existing == null ? new WindowRecord() : existing;
            if (record.windowStartMillis <= 0 || now - record.windowStartMillis >= windowMillis) {
                record.windowStartMillis = now;
                record.requestCount = 0;
            }
            record.lastTouchedMillis = now;
            if (record.requestCount >= maxRequests) {
                decision.allowed = false;
                decision.retryAfterMillis = record.windowStartMillis + windowMillis - now;
                return record;
            }
            record.requestCount += 1;
            decision.allowed = true;
            return record;
        });

        if (!decision.allowed) {
            long remainSeconds = Math.max(1L, (decision.retryAfterMillis + 999L) / 1000L);
            throw new ApiException(429, actionLabel + " 请求过于频繁，请 " + remainSeconds + " 秒后重试");
        }
    }

    private static class WindowRecord {
        long windowStartMillis;
        long lastTouchedMillis;
        int requestCount;
    }

    private static class Decision {
        boolean allowed;
        long retryAfterMillis;
    }
}
