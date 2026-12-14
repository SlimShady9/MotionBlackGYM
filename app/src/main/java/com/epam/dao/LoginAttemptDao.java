package com.epam.dao;

import java.util.Optional;
import java.util.function.UnaryOperator;

import com.epam.domain.LoginAttempt;

public interface LoginAttemptDao {
    Optional<LoginAttempt> findByUserId(Integer userId);

    /**
     * Applies a non-blocking state transformation atomically for an existing user.
     * An absent record starts with zero failures and no block.
     */
    LoginAttempt update(Integer userId, UnaryOperator<LoginAttempt> change);
}
