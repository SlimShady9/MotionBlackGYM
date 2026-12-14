package com.epam.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import com.epam.dao.LoginAttemptDao;
import com.epam.domain.LoginAttempt;

public class LoginAttemptService {
    private static final int MAX_ATTEMPTS = 3;
    private static final Duration BLOCK_DURATION = Duration.ofMinutes(15);

    private final LoginAttemptDao loginAttemptDao;
    private final Clock clock;

    public LoginAttemptService(LoginAttemptDao loginAttemptDao, Clock clock) {
        this.loginAttemptDao = Objects.requireNonNull(loginAttemptDao);
        this.clock = Objects.requireNonNull(clock);
    }

    public boolean hasReachedMaxAttempts(Integer userId) {
        return loginAttemptDao.findByUserId(userId)
            .map(attempt -> isBlocked(attempt, clock.instant()))
            .orElse(false);
    }

    public void recordFailedAttempt(Integer userId) {
        loginAttemptDao.update(userId, current -> {
            var now = clock.instant();
            if (isBlocked(current, now)) {
                return current;
            }
            int previousFailures = current.blockedUntil() == null ? current.failedAttempts() : 0;
            int failures = Math.min(previousFailures, MAX_ATTEMPTS - 1) + 1;
            Instant blockedUntil = failures >= MAX_ATTEMPTS ? now.plus(BLOCK_DURATION) : null;
            return new LoginAttempt(userId, failures, blockedUntil);
        });
    }

    public boolean recordSuccessfulAttempt(Integer userId) {
        var updated = loginAttemptDao.update(userId, current -> {
            if (isBlocked(current, clock.instant())) {
                return current;
            }
            return new LoginAttempt(userId, 0, null);
        });
        return updated.blockedUntil() == null;
    }

    private static boolean isBlocked(LoginAttempt attempt, Instant now) {
        return attempt.blockedUntil() != null && attempt.blockedUntil().isAfter(now);
    }
}
