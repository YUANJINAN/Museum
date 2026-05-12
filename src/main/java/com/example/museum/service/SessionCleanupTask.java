package com.example.museum.service;

import com.example.museum.repository.SessionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SessionCleanupTask {
    private static final Logger log = LoggerFactory.getLogger(SessionCleanupTask.class);

    private final SessionRepository sessionRepository;

    public SessionCleanupTask(SessionRepository sessionRepository) {
        this.sessionRepository = sessionRepository;
    }

    @Scheduled(fixedDelayString = "${app.auth.session-cleanup-ms:3600000}")
    public void cleanupExpiredSessions() {
        int deleted = sessionRepository.deleteExpired();
        if (deleted > 0) {
            log.info("Expired sessions cleaned: {}", deleted);
        }
    }
}
