package com.epam.service;

import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;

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
/**
 * AuthenticationService
 */
@Transactional
public class AuthenticationService {

    private TraineeDao traineeDao;
    private TrainerDao trainerDao;
    private PasswordHasher passwordHasher;

	public User validateCredentials(String username, String password) {


		User user = getUserByCredentials(username);

        if (!user.getIsActive()) {
            throw new InactiveUserException();
        }
        if (user.getPassword() == null || !passwordHasher.matches(password, user.getPassword())) {
            throw new InvalidCredentialsExcepcion(username);
        }
        return user;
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


	}

	private User getUserByCredentials(String username) {

        var trainee = traineeDao.findByUsername(username);
        var trainer = trainerDao.findByUsername(username);

        return trainee
            .<User>map(te -> te)
            .or(() -> trainer.map(tr -> tr))
            .orElseThrow(() -> new InvalidCredentialsExcepcion(username));
	}


	@Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    @Autowired
    public void setPasswordHasher(PasswordHasher passwordHasher) {
        this.passwordHasher = passwordHasher;
    }
}
