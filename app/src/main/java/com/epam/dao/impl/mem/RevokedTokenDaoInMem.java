package com.epam.dao.impl.mem;

import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import com.epam.dao.RevokedTokenDao;
import com.epam.domain.RevokedToken;
import com.epam.domain.exeception.AlreadyExistsException;

public class RevokedTokenDaoInMem implements RevokedTokenDao {
    private final ConcurrentHashMap<String, Instant> tokens = new ConcurrentHashMap<>();

    @Override
    public void save(RevokedToken token) {
        Objects.requireNonNull(token, "Revoked token is required");
        if (tokens.putIfAbsent(token.tokenId(), token.expiresAt()) != null) {
            throw new AlreadyExistsException("RevokedToken", token.tokenId());
        }
    }

    @Override
    public boolean contains(String tokenId) {
        RevokedToken.validateTokenId(tokenId);
        return tokens.containsKey(tokenId);
    }

    @Override
    public int deleteExpired(Instant cutoff) {
        Objects.requireNonNull(cutoff, "Expiration cutoff is required");
        var removed = new AtomicInteger();
        tokens.forEach((tokenId, expiresAt) -> {
            if (!expiresAt.isAfter(cutoff) && tokens.remove(tokenId, expiresAt)) {
                removed.incrementAndGet();
            }
        });
        return removed.get();
    }
}
