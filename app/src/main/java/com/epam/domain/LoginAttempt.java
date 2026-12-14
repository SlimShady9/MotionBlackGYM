package com.epam.domain;

import java.time.Instant;

public record LoginAttempt(Integer userId, int failedAttempts, Instant blockedUntil) {
    public LoginAttempt {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("User ID must be positive");
        }
        if (failedAttempts < 0) {
            throw new IllegalArgumentException("Failed attempts must not be negative");
        }
    }
}
