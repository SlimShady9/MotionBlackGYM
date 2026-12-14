package com.epam.service;

import java.util.Objects;
import java.util.Optional;

import com.epam.dao.TraineeDao;
import com.epam.dao.TrainerDao;
import com.epam.domain.Trainee;
import com.epam.domain.Trainer;
import com.epam.domain.User;
import com.epam.domain.exeception.InvalidCredentialsExcepcion;
import com.epam.domain.exeception.InactiveUserException;
import com.epam.dto.request.ChangePasswordRequest;
import com.epam.service.util.PasswordHasher;
import com.epam.service.util.validator.AuthenticationValidator;

import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
/**
 * AuthenticationService
 */
@Slf4j
@Transactional
public class AuthenticationService {

    private final TraineeDao traineeDao;
    private final TrainerDao trainerDao;
    private final PasswordHasher passwordHasher;

    public AuthenticationService(
        TraineeDao traineeDao,
        TrainerDao trainerDao,
        PasswordHasher passwordHasher
    ) {
        this.traineeDao = traineeDao;
        this.trainerDao = trainerDao;
        this.passwordHasher = passwordHasher;
    }

	public User validateCredentials(String username, String password) {
		User user = getUserByCredentials(username);

        if (!user.getIsActive()) {
            log.warn("Authentication failed: inactive user");
            throw new InactiveUserException();
        }
        if (user.getPassword() == null || !passwordHasher.matches(password, user.getPassword())) {
            log.warn("Authentication failed: invalid credentials");
            throw new InvalidCredentialsExcepcion(username);
        }
        log.debug("Authentication succeeded");
        return user;
	}

    public Optional<User> findActiveUserById(Integer id) {
        return traineeDao.get(id).<User>map(user -> user)
            .or(() -> trainerDao.get(id).map(user -> user))
            .filter(user -> Boolean.TRUE.equals(user.getIsActive()));
    }

    public Optional<Integer> findUserIdByUsername(String username) {
        return findUserByUsername(username).map(User::getUserId);
    }

	public void changePassword(ChangePasswordRequest changePasswordRequest) {
	    Objects.requireNonNull(changePasswordRequest, "Change password request is missing");
		AuthenticationValidator.validateUsername(changePasswordRequest.username());
		AuthenticationValidator.validatePassword(changePasswordRequest.password());
		AuthenticationValidator.validatePassword(changePasswordRequest.newPassword());

		User user = validateCredentials(
		    changePasswordRequest.username(),
			changePasswordRequest.password()
		);

		String hashedPassword = passwordHasher.hashPassword(changePasswordRequest.newPassword());

		switch (user) {
			case Trainer tr -> {
			    tr.setPassword(hashedPassword);
			    trainerDao.update(tr);
			}
			case Trainee te -> {
			    te.setPassword(hashedPassword);
			    traineeDao.update(te);
			}
			default -> throw new UnsupportedOperationException("Unsupported user type for password change");
		}
        log.info("Password update submitted");

	}

	private User getUserByCredentials(String username) {
        return findUserByUsername(username)
            .orElseThrow(() -> {
                log.warn("Authentication failed: invalid credentials");
                return new InvalidCredentialsExcepcion(username);
            });
	}

    private Optional<User> findUserByUsername(String username) {
        var trainee = traineeDao.findByUsername(username);
        return trainee
            .<User>map(te -> te)
            .or(() -> trainerDao.findByUsername(username).map(tr -> tr));
    }
}
