package com.epam.dao;

import java.time.Instant;

import com.epam.domain.RevokedToken;

public interface RevokedTokenDao {
    void save(RevokedToken token);

    boolean contains(String tokenId);

    int deleteExpired(Instant cutoff);
}
