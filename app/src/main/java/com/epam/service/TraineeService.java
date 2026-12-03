package com.epam.service;

import java.util.List;
import java.util.HashSet;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import com.epam.dao.TraineeDao;
import com.epam.dao.TrainerDao;
import com.epam.dao.TrainingDao;
import com.epam.domain.Trainee;
import com.epam.domain.Trainer;
import com.epam.domain.exeception.EntityNotFoundException;
import com.epam.domain.exeception.StateConflictException;
import com.epam.dto.request.CreateTraineeRequest;
import com.epam.dto.request.UpdateTraineeRequest;
import com.epam.dto.response.CreatedUserResponse;
import com.epam.dto.response.TraineeResponse;
import com.epam.dto.response.TrainerResponse;
import com.epam.service.util.PasswordGenerator;
import com.epam.service.util.PasswordHasher;
import com.epam.service.util.UsernameGenerator;
import com.epam.service.util.validator.TraineeValidator;
import com.epam.service.util.validator.UserValidator;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Transactional
public class TraineeService {

    private TraineeDao traineeDao;
    private TrainingDao trainingDao;
    private TrainerDao trainerDao;
    private PasswordGenerator passwordGenerator;
    private PasswordHasher passwordHasher;
    private UsernameGenerator usernameGenerator;

    public CreatedUserResponse createTrainee(CreateTraineeRequest request) {
        Objects.requireNonNull(request, "Trainee request must not be null");
        UserValidator.validateNames(request.firstName(), request.lastName());
        TraineeValidator.validateDateOfBirth(request.dateOfBirth());
        var username = usernameGenerator.generateUsername(request.firstName(), request.lastName());
        var password = passwordGenerator.generatePassword();
        var trainee = request.toEntity();
        trainee.setUserName(username);
        trainee.setPassword(passwordHasher.hashPassword(password));
        trainee.setIsActive(true);
        traineeDao.save(trainee);
        log.info("Created trainee with id {}", trainee.getUserId());
        return new CreatedUserResponse(trainee.getUserId(), username, password);
    }

    public TraineeResponse getTrainee(Integer id) {
        UserValidator.validateId(id);
        log.debug("Getting trainee with id {}", id);
        return TraineeResponse.fromEntity(findTrainee(id));
    }

    @Transactional(readOnly = true)
    public TraineeResponse getTraineeByUsername(String userName) {
        log.debug("Getting trainee by username");
        var trainee = traineeDao.findByUsername(userName)
            .orElseThrow(() -> new EntityNotFoundException(Trainee.class.getName()));
        return TraineeResponse.fromEntity(trainee);
    }

    public List<TraineeResponse> getAllTrainees() {
        log.debug("Getting all trainees");
        return traineeDao.getAll().stream().map(TraineeResponse::fromEntity).toList();
    }

    public TraineeResponse updateTrainee(UpdateTraineeRequest request) {
        Objects.requireNonNull(request, "Trainee request must not be null");
        UserValidator.validateId(request.userId());
        var trainee = findTrainee(request.userId());
        UserValidator.validateNames(request.firstName(), request.lastName());
        TraineeValidator.validateDateOfBirth(request.dateOfBirth());
        // Usernames stay stable even when the profile's names change.
        request.applyTo(trainee);
        traineeDao.update(trainee);
        log.info("Updated trainee with id {}", trainee.getUserId());
        return TraineeResponse.fromEntity(trainee);
    }

    public TraineeResponse updateTraineeProfile(String username, UpdateTraineeRequest request, Boolean active) {
        Objects.requireNonNull(request, "Trainee request must not be null");
        Objects.requireNonNull(active, "Active status must not be null");
        var trainee = findTraineeByUsername(username);
        UserValidator.validateNames(request.firstName(), request.lastName());
        TraineeValidator.validateDateOfBirth(request.dateOfBirth());
        request.applyTo(trainee);
        // Profile replacement is repeatable; the separate status transition rejects repeats.
        trainee.setIsActive(active);
        traineeDao.update(trainee);
        return TraineeResponse.fromEntity(trainee);
    }

    @Transactional(readOnly = true)
    public List<TraineeResponse> getTraineesAssignedToTrainer(String trainerUsername) {
        var trainer = trainerDao.findByUsername(trainerUsername)
            .orElseThrow(() -> new EntityNotFoundException(Trainer.class.getName()));
        return traineeDao.getAll().stream()
            .filter(trainee -> traineeDao.getAssignedTrainerIds(trainee.getUserId()).contains(trainer.getUserId()))
            .map(TraineeResponse::fromEntity).toList();
    }

    public void deleteTrainee(Integer id) {
        UserValidator.validateId(id);
        var trainee = findTrainee(id);
        if (trainingDao.getAll().stream().anyMatch(training ->
            training.getTrainees().stream().anyMatch(traineeInTraining ->
                Objects.equals(id, traineeInTraining.getUserId()))
        )) {
            log.warn("Cannot delete trainee with id {}: trainings exist", id);
            throw new IllegalStateException("Cannot delete trainee with associated trainings: " + id);
        }
        traineeDao.delete(trainee);
        log.info("Deleted trainee with id {}", id);
    }

    public void deleteTraineeByUsername(String userName) {
        var trainee = findTraineeByUsername(userName);
        // REST task requires deleting shared trainings, but not their other participants.
        for (var training : trainingDao.findForTrainee(trainee.getUserId(), null, null, null, null)) {
            trainingDao.delete(training);
        }
        traineeDao.delete(trainee);
        log.info("Deleted trainee with id {} and updated associated trainings", trainee.getUserId());
    }

    @Transactional(readOnly = true)
    public List<TrainerResponse> getAssignedTrainers(String traineeUsername) {
        var trainee = findTraineeByUsername(traineeUsername);
        log.debug("Finding assigned trainers for trainee with id {}", trainee.getUserId());
        var ids = traineeDao.getAssignedTrainerIds(trainee.getUserId());
        return trainerDao.getAll().stream().filter(trainer -> ids.contains(trainer.getUserId()))
            .map(TrainerResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public List<TrainerResponse> getUnassignedTrainers(String traineeUsername) {
        var trainee = findTraineeByUsername(traineeUsername);
        log.debug("Finding unassigned trainers for trainee with id {}", trainee.getUserId());
        var ids = traineeDao.getAssignedTrainerIds(trainee.getUserId());
        // The REST task only considers active unassigned trainers available.
        return trainerDao.getAll().stream()
            .filter(trainer -> Boolean.TRUE.equals(trainer.getIsActive()) && !ids.contains(trainer.getUserId()))
            .map(TrainerResponse::fromEntity).toList();
    }

    public void updateAssignedTrainers(String traineeUsername, List<String> trainerUsernames) {
        var trainee = findTraineeByUsername(traineeUsername);
        Objects.requireNonNull(trainerUsernames, "Trainer usernames must not be null");
        var trainers = trainerUsernames.stream()
            .map(username -> trainerDao.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException(Trainer.class.getName())))
            .toList();
        if (new HashSet<>(trainers.stream().map(Trainer::getUserId).toList()).size() != trainers.size()) {
            throw new IllegalArgumentException("Trainer usernames must be unique");
        }
        traineeDao.replaceAssignedTrainers(trainee.getUserId(), trainers);
        log.info("Updated trainers assigned to trainee with id {}", trainee.getUserId());
    }

    private Trainee findTraineeByUsername(String userName) {
        return traineeDao.findByUsername(userName)
            .orElseThrow(() -> new EntityNotFoundException(Trainee.class.getName()));
    }

    public void activateTrainee(Integer id) {
        updateTraineeStatus(id, Boolean.TRUE);
    }

    public void deactivateTrainee(Integer id) {
        updateTraineeStatus(id, Boolean.FALSE);
    }

    private Trainee findTrainee(Integer id) {
        return traineeDao.get(id).orElseThrow(() -> new EntityNotFoundException(Trainee.class.getName()));
    }

    private void updateTraineeStatus(Integer id, Boolean state) {
        UserValidator.validateId(id);
        var trainee = findTrainee(id);
        if (state.equals(trainee.getIsActive())) {
            throw new StateConflictException("Cannot update trainee as already has the state");
        }
        trainee.setIsActive(state);
        traineeDao.update(trainee);
    }
    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    @Autowired
    public void setTrainingDao(TrainingDao trainingDao) {
        this.trainingDao = trainingDao;
    }

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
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
