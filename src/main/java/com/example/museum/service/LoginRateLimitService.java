package com.example.museum.service;

import com.example.museum.api.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginRateLimitService {
    private final long windowMillis;
    private final int maxFailures;
    private final long lockMillis;
    private final ConcurrentHashMap<String, AttemptRecord> records = new ConcurrentHashMap<>();

    public LoginRateLimitService(
            @Value("${app.auth.login.window-seconds:600}") long windowSeconds,
            @Value("${app.auth.login.max-failures:5}") int maxFailures,
            @Value("${app.auth.login.lock-seconds:900}") long lockSeconds
    ) {
        this.windowMillis = Math.max(60_000L, windowSeconds * 1000L);
        this.maxFailures = Math.max(1, maxFailures);
        this.lockMillis = Math.max(60_000L, lockSeconds * 1000L);
    }

    public void checkAllowed(String login, String clientIp) {
        String key = buildKey(login, clientIp);
        AttemptRecord record = records.get(key);
        if (record == null) {
            return;
        }
        long now = System.currentTimeMillis();
        long lockedUntil = record.lockedUntilMillis;
        if (lockedUntil > now) {
            long remainSeconds = Math.max(1, (lockedUntil - now + 999L) / 1000L);
            throw new ApiException(429, "登录尝试过于频繁，请 " + remainSeconds + " 秒后再试");
        }
    }

    public void recordFailure(String login, String clientIp) {
        String key = buildKey(login, clientIp);
        long now = System.currentTimeMillis();
        records.compute(key, (k, old) -> {
            AttemptRecord record = old == null ? new AttemptRecord() : old;
            if (now - record.windowStartMillis > windowMillis || record.windowStartMillis <= 0) {
                record.windowStartMillis = now;
                record.failureCount = 0;
            }
            record.failureCount += 1;
            record.lastTouchedMillis = now;
            if (record.failureCount >= maxFailures) {
                record.lockedUntilMillis = now + lockMillis;
                record.windowStartMillis = now;
                record.failureCount = 0;
            }
            return record;
        });
    }

    public void recordSuccess(String login, String clientIp) {
        records.remove(buildKey(login, clientIp));
    }

    @Scheduled(fixedDelayString = "${app.auth.login.cleanup-ms:300000}")
    public void cleanup() {
        long now = System.currentTimeMillis();
        long ttl = Math.max(windowMillis, lockMillis) * 2;
        Iterator<Map.Entry<String, AttemptRecord>> it = records.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, AttemptRecord> entry = it.next();
            AttemptRecord record = entry.getValue();
            if (record == null) {
                it.remove();
                continue;
            }
            boolean lockExpired = record.lockedUntilMillis <= now;
            boolean stale = (now - record.lastTouchedMillis) > ttl;
            if (lockExpired && stale) {
                it.remove();
            }
        }
    }

    private String buildKey(String login, String clientIp) {
        String loginPart = login == null ? "" : login.trim().toLowerCase();
        String ipPart = clientIp == null ? "" : clientIp.trim();
        return loginPart + "|" + ipPart;
    }

    private static class AttemptRecord {
        long windowStartMillis;
        long lastTouchedMillis;
        int failureCount;
        long lockedUntilMillis;
    }
}
