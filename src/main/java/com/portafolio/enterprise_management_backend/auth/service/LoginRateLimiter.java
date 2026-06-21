package com.portafolio.enterprise_management_backend.auth.service;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LoginRateLimiter {

    public static final int MAX_ATTEMPTS = 5;
    public static final Duration BLOCK_DURATION = Duration.ofMinutes(15);

    private final Clock clock;
    private final ConcurrentHashMap<String, AttemptRecord> attempts = new ConcurrentHashMap<>();

    public LoginRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public boolean isBlocked(String ip) {
        AttemptRecord record = attempts.get(ip);
        if (record == null || record.blockedUntil() == null) return false;
        if (Instant.now(clock).isBefore(record.blockedUntil())) return true;
        attempts.remove(ip);
        return false;
    }

    public void recordFailedAttempt(String ip) {
        attempts.compute(ip, (key, record) -> {
            int count = (record == null ? 0 : record.count()) + 1;
            Instant blockedUntil = count >= MAX_ATTEMPTS ? Instant.now(clock).plus(BLOCK_DURATION) : null;
            return new AttemptRecord(count, blockedUntil);
        });
    }

    public void resetAttempts(String ip) {
        attempts.remove(ip);
    }

    private record AttemptRecord(int count, Instant blockedUntil) {}
}
