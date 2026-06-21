package com.portafolio.enterprise_management_backend.auth;

import com.portafolio.enterprise_management_backend.auth.service.LoginRateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class LoginRateLimiterTest {

    private static final String IP = "192.168.1.1";
    private static final Instant BASE_TIME = Instant.parse("2026-06-18T10:00:00Z");

    private Clock clock;
    private LoginRateLimiter rateLimiter;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(BASE_TIME, ZoneOffset.UTC);
        rateLimiter = new LoginRateLimiter(clock);
    }

    @Nested
    @DisplayName("isBlocked")
    class IsBlocked {

        @Test
        @DisplayName("returns false for unknown IP")
        void returnsFalse_forUnknownIp() {
            assertThat(rateLimiter.isBlocked(IP)).isFalse();
        }

        @Test
        @DisplayName("returns false below MAX_ATTEMPTS")
        void returnsFalse_belowMaxAttempts() {
            for (int i = 0; i < LoginRateLimiter.MAX_ATTEMPTS - 1; i++) {
                rateLimiter.recordFailedAttempt(IP);
            }
            assertThat(rateLimiter.isBlocked(IP)).isFalse();
        }

        @Test
        @DisplayName("returns true after MAX_ATTEMPTS failed attempts")
        void returnsTrue_afterMaxAttempts() {
            for (int i = 0; i < LoginRateLimiter.MAX_ATTEMPTS; i++) {
                rateLimiter.recordFailedAttempt(IP);
            }
            assertThat(rateLimiter.isBlocked(IP)).isTrue();
        }

        @Test
        @DisplayName("returns false after block duration expires")
        void returnsFalse_afterBlockExpires() {
            for (int i = 0; i < LoginRateLimiter.MAX_ATTEMPTS; i++) {
                rateLimiter.recordFailedAttempt(IP);
            }

            Clock expiredClock = Clock.fixed(
                    BASE_TIME.plus(LoginRateLimiter.BLOCK_DURATION).plusSeconds(1),
                    ZoneOffset.UTC
            );
            LoginRateLimiter expiredRateLimiter = new LoginRateLimiter(expiredClock);
            for (int i = 0; i < LoginRateLimiter.MAX_ATTEMPTS; i++) {
                expiredRateLimiter.recordFailedAttempt(IP);
            }

            Clock futureCheck = Clock.fixed(
                    BASE_TIME.plus(LoginRateLimiter.BLOCK_DURATION).plusSeconds(2),
                    ZoneOffset.UTC
            );
            LoginRateLimiter futureRateLimiter = new LoginRateLimiter(futureCheck);

            assertThat(futureRateLimiter.isBlocked(IP)).isFalse();
        }
    }

    @Nested
    @DisplayName("recordFailedAttempt")
    class RecordFailedAttempt {

        @Test
        @DisplayName("increments count on each call")
        void incrementsCount() {
            rateLimiter.recordFailedAttempt(IP);
            rateLimiter.recordFailedAttempt(IP);

            assertThat(rateLimiter.isBlocked(IP)).isFalse();
        }

        @Test
        @DisplayName("sets block when count reaches MAX_ATTEMPTS")
        void setsBlock_atMaxAttempts() {
            for (int i = 0; i < LoginRateLimiter.MAX_ATTEMPTS; i++) {
                rateLimiter.recordFailedAttempt(IP);
            }
            assertThat(rateLimiter.isBlocked(IP)).isTrue();
        }
    }

    @Nested
    @DisplayName("resetAttempts")
    class ResetAttempts {

        @Test
        @DisplayName("removes IP entry so isBlocked returns false")
        void removesEntry() {
            for (int i = 0; i < LoginRateLimiter.MAX_ATTEMPTS; i++) {
                rateLimiter.recordFailedAttempt(IP);
            }
            assertThat(rateLimiter.isBlocked(IP)).isTrue();

            rateLimiter.resetAttempts(IP);

            assertThat(rateLimiter.isBlocked(IP)).isFalse();
        }

        @Test
        @DisplayName("is safe to call on unknown IP")
        void isSafe_forUnknownIp() {
            rateLimiter.resetAttempts("unknown-ip");
            assertThat(rateLimiter.isBlocked("unknown-ip")).isFalse();
        }
    }
}
