package com.epam.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import org.springframework.scheduling.annotation.Scheduled;

import com.epam.dao.RevokedTokenDao;
import com.epam.domain.RevokedToken;

public class RevokedTokenService {
    private final RevokedTokenDao revokedTokenDao;
    private final Clock clock;

    public RevokedTokenService(RevokedTokenDao revokedTokenDao, Clock clock) {
        this.revokedTokenDao = Objects.requireNonNull(revokedTokenDao);
        this.clock = Objects.requireNonNull(clock);
    }

    public void revoke(String tokenId, Instant expiresAt) {
        revokedTokenDao.save(new RevokedToken(tokenId, expiresAt));
    }

    public boolean isRevoked(String tokenId) {
        return revokedTokenDao.contains(tokenId);
    }

    @Scheduled(initialDelay = 1, fixedDelay = 1, timeUnit = TimeUnit.HOURS)
    public void deleteExpiredTokens() {
        revokedTokenDao.deleteExpired(clock.instant());
    }
}
