package com.epam.service;

import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import com.epam.dao.TrainerDao;
import com.epam.dao.TraineeDao;
import com.epam.dao.TrainingDao;
import com.epam.domain.Trainer;
import com.epam.domain.exeception.EntityNotFoundException;
import com.epam.domain.exeception.StateConflictException;
import com.epam.dto.request.CreateTrainerRequest;
import com.epam.dto.request.UpdateTrainerRequest;
import com.epam.dto.response.CreatedUserResponse;
import com.epam.dto.response.TrainerResponse;
import com.epam.service.util.PasswordGenerator;
import com.epam.service.util.PasswordHasher;
import com.epam.service.util.UsernameGenerator;
import com.epam.service.util.validator.TrainerValidator;
import com.epam.service.util.validator.UserValidator;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Transactional
public class TrainerService {

    private TrainerDao trainerDao;
    private TrainingDao trainingDao;
    private TraineeDao traineeDao;
    private PasswordGenerator passwordGenerator;
    private PasswordHasher passwordHasher;
    private UsernameGenerator usernameGenerator;

    public CreatedUserResponse createTrainer(CreateTrainerRequest request) {
        Objects.requireNonNull(request, "Trainer request must not be null");
        UserValidator.validateNames(request.firstName(), request.lastName());
        TrainerValidator.validateSpecialization(request.specialization());
        var username = usernameGenerator.generateUsername(request.firstName(), request.lastName());
        var password = passwordGenerator.generatePassword();
        var trainer = request.toEntity();
        trainer.setUserName(username);
        trainer.setPassword(passwordHasher.hashPassword(password));
        trainer.setIsActive(true);
        trainerDao.save(trainer);
        log.info("Created trainer with id {}", trainer.getUserId());
        return new CreatedUserResponse(trainer.getUserId(), username, password);
    }

    public TrainerResponse getTrainer(Integer id) {
        UserValidator.validateId(id);
        log.debug("Getting trainer with id {}", id);
        return TrainerResponse.fromEntity(findTrainer(id));
    }

    @Transactional(readOnly = true)
    public TrainerResponse getTrainerByUsername(String userName) {
        log.debug("Getting trainer by username");
        var trainer = trainerDao.findByUsername(userName)
            .orElseThrow(() -> new EntityNotFoundException(Trainer.class.getName()));
        return TrainerResponse.fromEntity(trainer);
    }

    public List<TrainerResponse> getAllTrainers() {
        log.debug("Getting all trainers");
        return trainerDao.getAll().stream().map(TrainerResponse::fromEntity).toList();
    }

    public TrainerResponse updateTrainer(UpdateTrainerRequest request) {
        Objects.requireNonNull(request, "Trainer request must not be null");
        UserValidator.validateId(request.userId());
        UserValidator.validateNames(request.firstName(), request.lastName());
        TrainerValidator.validateSpecialization(request.specialization());
        var trainer = findTrainer(request.userId());
        // Usernames stay stable even when the profile's names change.
        request.applyTo(trainer);
        trainerDao.update(trainer);
        log.info("Updated trainer with id {}", trainer.getUserId());
        return TrainerResponse.fromEntity(trainer);
    }

    public TrainerResponse updateTrainerProfile(String username, String firstName, String lastName, Boolean active) {
        Objects.requireNonNull(active, "Active status must not be null");
        UserValidator.validateNames(firstName, lastName);
        var trainer = trainerDao.findByUsername(username)
            .orElseThrow(() -> new EntityNotFoundException(Trainer.class.getName()));
        trainer.setFirstName(firstName);
        trainer.setLastName(lastName);
        // Specialization is read-only in the REST profile update.
        trainer.setIsActive(active);
        trainerDao.update(trainer);
        return TrainerResponse.fromEntity(trainer);
    }

    public void deleteTrainer(Integer id) {
        UserValidator.validateId(id);
        var trainer = findTrainer(id);
        if (trainingDao.getAll().stream().anyMatch(training ->
            training.getTrainer() != null && Objects.equals(id, training.getTrainer().getUserId())
        )) {
            log.warn("Cannot delete trainer with id {}: trainings exist", id);
            throw new IllegalStateException("Cannot delete trainer with associated trainings: " + id);
        }
        var remainingTrainers = trainerDao.getAll().stream()
            .filter(candidate -> !Objects.equals(candidate.getUserId(), id)).toList();
        for (var trainee : traineeDao.getAll()) {
            var assigned = traineeDao.getAssignedTrainerIds(trainee.getUserId());
            if (assigned.contains(id)) {
                traineeDao.replaceAssignedTrainers(trainee.getUserId(), remainingTrainers.stream()
                    .filter(candidate -> assigned.contains(candidate.getUserId())).toList());
            }
        }
        trainerDao.delete(trainer);
        log.info("Deleted trainer with id {}", id);
    }

    public void activateTrainer(Integer id) {
        updateTrainerStatus(id, true);
    }

    public void deactivateTrainer(Integer id) {
        updateTrainerStatus(id, false);
    }

    private void updateTrainerStatus(Integer id, boolean active) {
        UserValidator.validateId(id);
        var trainer = findTrainer(id);
        if (Boolean.valueOf(active).equals(trainer.getIsActive())) {
            throw new StateConflictException("Cannot update trainer as already has the state");
        }
        trainer.setIsActive(active);
        trainerDao.update(trainer);
        log.info("Updated trainer status for id {}", id);
    }

    private Trainer findTrainer(Integer id) {
        return trainerDao.get(id).orElseThrow(() -> new EntityNotFoundException(Trainer.class.getName()));
    }

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    @Autowired
    public void setTrainingDao(TrainingDao trainingDao) {
        this.trainingDao = trainingDao;
    }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    @Autowired
    public void setPasswordGenerator(PasswordGenerator passwordGenerator) {
        this.passwordGenerator = passwordGenerator;
    }

    @Autowired
    public void setPasswordHasher(PasswordHasher passwordHasher) {
        this.passwordHasher = passwordHasher;
    }

    @Autowired
    public void setUsernameGenerator(UsernameGenerator usernameGenerator) {
        this.usernameGenerator = usernameGenerator;
    }

}
