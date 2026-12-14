package com.epam.dao.impl.dba;

import java.time.Instant;
import java.util.Objects;

import org.springframework.transaction.annotation.Transactional;

import com.epam.dao.RevokedTokenDao;
import com.epam.dao.entity.RevokedTokenEntity;
import com.epam.domain.RevokedToken;
import com.epam.domain.exeception.AlreadyExistsException;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Transactional
public class RevokedTokenDbDao implements RevokedTokenDao {
    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public void save(RevokedToken token) {
        Objects.requireNonNull(token, "Revoked token is required");
        if (entityManager.find(RevokedTokenEntity.class, token.tokenId()) != null) {
            throw new AlreadyExistsException("RevokedToken", token.tokenId());
        }
        var entity = new RevokedTokenEntity();
        entity.setTokenId(token.tokenId());
        entity.setExpiresAt(token.expiresAt());
        entityManager.persist(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean contains(String tokenId) {
        RevokedToken.validateTokenId(tokenId);
        return entityManager.createQuery(
            "select count(token) from RevokedTokenEntity token where token.tokenId = :tokenId", Long.class)
            .setParameter("tokenId", tokenId)
            .getSingleResult() > 0;
    }

    @Override
    public int deleteExpired(Instant cutoff) {
        Objects.requireNonNull(cutoff, "Expiration cutoff is required");
        return entityManager.createQuery("delete from RevokedTokenEntity token where token.expiresAt <= :cutoff")
            .setParameter("cutoff", cutoff)
            .executeUpdate();
    }
}
