package com.epam.dao.impl.dba;

import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import com.epam.dao.LoginAttemptDao;
import com.epam.dao.entity.LoginAttemptEntity;
import com.epam.dao.entity.UserEntity;
import com.epam.domain.LoginAttempt;
import com.epam.domain.exeception.EntityNotFoundException;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

@Transactional
public class LoginAttemptDbDao implements LoginAttemptDao {
    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional(readOnly = true)
    public Optional<LoginAttempt> findByUserId(Integer userId) {
        requireUserId(userId);
        return Optional.ofNullable(entityManager.find(LoginAttemptEntity.class, userId))
            .map(LoginAttemptDbDao::toDomain);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public LoginAttempt update(Integer userId, UnaryOperator<LoginAttempt> change) {
        requireUserId(userId);
        Objects.requireNonNull(change, "Login attempt update is required");

        var user = entityManager.find(UserEntity.class, userId, LockModeType.PESSIMISTIC_WRITE);
        if (user == null) {
            throw new EntityNotFoundException(UserEntity.class.getName());
        }
        var entity = entityManager.find(LoginAttemptEntity.class, userId);
        var current = entity == null ? new LoginAttempt(userId, 0, null) : toDomain(entity);
        var updated = Objects.requireNonNull(change.apply(current), "Login attempt update returned null");
        if (!userId.equals(updated.userId())) {
            throw new IllegalArgumentException("Login attempt user ID cannot be changed");
        }
        if (entity == null) {
            entity = new LoginAttemptEntity();
            entity.setUser(user);
            entityManager.persist(entity);
        }
        entity.setFailedAttempts(updated.failedAttempts());
        entity.setBlockedUntil(updated.blockedUntil());
        return updated;
    }

    private static LoginAttempt toDomain(LoginAttemptEntity entity) {
        return new LoginAttempt(entity.getUserId(), entity.getFailedAttempts(), entity.getBlockedUntil());
    }

    private static void requireUserId(Integer userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("User ID must be positive");
        }
    }
}
