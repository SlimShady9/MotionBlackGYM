package com.epam.dao.impl.mem;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

import com.epam.dao.LoginAttemptDao;
import com.epam.dao.TraineeDao;
import com.epam.dao.TrainerDao;
import com.epam.domain.LoginAttempt;
import com.epam.domain.exeception.EntityNotFoundException;

public class LoginAttemptDaoInMem implements LoginAttemptDao {
    private final ConcurrentHashMap<Integer, LoginAttempt> attempts = new ConcurrentHashMap<>();
    private final TraineeDao traineeDao;
    private final TrainerDao trainerDao;

    public LoginAttemptDaoInMem(TraineeDao traineeDao, TrainerDao trainerDao) {
        this.traineeDao = traineeDao;
        this.trainerDao = trainerDao;
    }

    @Override
    public Optional<LoginAttempt> findByUserId(Integer userId) {
        requireUserId(userId);
        if (traineeDao.get(userId).isEmpty() && trainerDao.get(userId).isEmpty()) {
            attempts.remove(userId);
            return Optional.empty();
        }
        return Optional.ofNullable(attempts.get(userId));
    }

    @Override
    public LoginAttempt update(Integer userId, UnaryOperator<LoginAttempt> change) {
        requireUserId(userId);
        Objects.requireNonNull(change, "Login attempt update is required");
        return attempts.compute(userId, (id, current) -> {
            if (traineeDao.get(id).isEmpty() && trainerDao.get(id).isEmpty()) {
                throw new EntityNotFoundException("User");
            }
            var updated = Objects.requireNonNull(
                change.apply(current == null ? new LoginAttempt(id, 0, null) : current),
                "Login attempt update returned null");
            if (!id.equals(updated.userId())) {
                throw new IllegalArgumentException("Login attempt user ID cannot be changed");
            }
            return updated;
        });
    }

    private static void requireUserId(Integer userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("User ID must be positive");
        }
    }
}
