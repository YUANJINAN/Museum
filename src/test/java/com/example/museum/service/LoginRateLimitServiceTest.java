package com.example.museum.service;

import com.example.museum.api.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginRateLimitServiceTest {

    @Test
    void shouldLockWhenFailuresReachThreshold() {
        LoginRateLimitService service = new LoginRateLimitService(600, 3, 900);
        String login = "admin";
        String ip = "127.0.0.1";

        service.recordFailure(login, ip);
        service.recordFailure(login, ip);
        service.recordFailure(login, ip);

        ApiException ex = assertThrows(ApiException.class, () -> service.checkAllowed(login, ip));
        assertEquals(429, ex.getCode());
    }

    @Test
    void shouldIsolateDifferentIpAndAllowAfterSuccessReset() {
        LoginRateLimitService service = new LoginRateLimitService(600, 2, 900);
        String login = "admin";
        String blockedIp = "127.0.0.1";
        String otherIp = "127.0.0.2";

        service.recordFailure(login, blockedIp);
        service.recordFailure(login, blockedIp);

        assertThrows(ApiException.class, () -> service.checkAllowed(login, blockedIp));
        assertDoesNotThrow(() -> service.checkAllowed(login, otherIp));

        service.recordSuccess(login, blockedIp);
        assertDoesNotThrow(() -> service.checkAllowed(login, blockedIp));
    }
}
