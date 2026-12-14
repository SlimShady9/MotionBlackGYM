package com.epam.facade;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import com.epam.dao.TrainingTypeDao;
import com.epam.domain.User;
import com.epam.dto.request.ChangePasswordRequest;
import com.epam.dto.request.CreateTraineeRequest;
import com.epam.dto.request.CreateTrainerRequest;
import com.epam.dto.request.CreateTrainingRequest;
import com.epam.dto.request.Credentials;
import com.epam.dto.request.TraineeTrainingFilter;
import com.epam.dto.request.TrainerTrainingFilter;
import com.epam.dto.request.UpdateTraineeRequest;
import com.epam.dto.request.UpdateTrainerRequest;
import com.epam.dto.request.UpdateTrainingRequest;
import com.epam.dto.response.CreatedUserResponse;
import com.epam.dto.response.TraineeResponse;
import com.epam.dto.response.TrainerResponse;
import com.epam.dto.response.TrainingResponse;
import com.epam.service.AuthenticationService;
import com.epam.service.RevokedTokenService;
import com.epam.service.TraineeService;
import com.epam.service.TrainerService;
import com.epam.service.TrainingService;
import com.epam.service.util.validator.AuthenticationValidator;

public class GymFacade {

    private final TraineeService traineeService;
    private final TrainerService trainerService;
    private final TrainingService trainingService;
    private final AuthenticationService authenticationService;
    private final RevokedTokenService revokedTokenService;

    public GymFacade(
        TraineeService traineeService,
        TrainerService trainerService,
        TrainingService trainingService,
        AuthenticationService authenticationService,
        RevokedTokenService revokedTokenService
    ) {
        this.traineeService = traineeService;
        this.trainerService = trainerService;
        this.trainingService = trainingService;
        this.authenticationService = authenticationService;
        this.revokedTokenService = revokedTokenService;
    }

    public void revokeToken(String tokenId, Instant expiresAt) {
        revokedTokenService.revoke(tokenId, expiresAt);
    }

    public void changePassword(ChangePasswordRequest request) {
        authenticationService.changePassword(request);
    }

    public User validateCredentials(Credentials credentials) {
        Objects.requireNonNull(credentials, "Credentials are required");
        AuthenticationValidator.validateUsername(credentials.username());
        AuthenticationValidator.validatePassword(credentials.password());
        return authenticationService.validateCredentials(credentials.username(), credentials.password());
    }

    public CreatedUserResponse createTrainee(CreateTraineeRequest request) {
        return traineeService.createTrainee(request);
    }

    public TraineeResponse getTrainee(Integer id) {
        return traineeService.getTrainee(id);
    }

    public TraineeResponse getTraineeByUsername(String userName) {
        return traineeService.getTraineeByUsername(userName);
    }

    public List<TraineeResponse> getAllTrainees() {
        return traineeService.getAllTrainees();
    }

    public TraineeResponse updateTrainee(UpdateTraineeRequest request) {
        return traineeService.updateTrainee(request);
    }

    public TraineeResponse updateTraineeProfile(String username, UpdateTraineeRequest request, Boolean active) {
        return traineeService.updateTraineeProfile(username, request, active);
    }

    public List<TraineeResponse> getTraineesAssignedToTrainer(String trainerUsername) {
        return traineeService.getTraineesAssignedToTrainer(trainerUsername);
    }

    public void activateTrainee(Integer id) {
        traineeService.activateTrainee(id);
    }

    public void deactivateTrainee(Integer id) {
        traineeService.deactivateTrainee(id);
    }

    public void deleteTrainee(Integer id) {
        traineeService.deleteTrainee(id);
    }

    public void deleteTraineeByUsername(String userName) {
        traineeService.deleteTraineeByUsername(userName);
    }

    public List<TrainerResponse> getAssignedTrainers(String traineeUsername) {
        return traineeService.getAssignedTrainers(traineeUsername);
    }

    public List<TrainerResponse> getUnassignedTrainers(String traineeUsername) {
        return traineeService.getUnassignedTrainers(traineeUsername);
    }

    public void updateAssignedTrainers(String traineeUsername, List<String> trainerUsernames) {
        traineeService.updateAssignedTrainers(traineeUsername, trainerUsernames);
    }

    public CreatedUserResponse createTrainer(CreateTrainerRequest request) {
        return trainerService.createTrainer(request);
    }

    public TrainerResponse getTrainer(Integer id) {
        return trainerService.getTrainer(id);
    }

    public TrainerResponse getTrainerByUsername(String userName) {
        return trainerService.getTrainerByUsername(userName);
    }

    public List<TrainerResponse> getAllTrainers() {
        return trainerService.getAllTrainers();
    }

    public TrainerResponse updateTrainer(UpdateTrainerRequest request) {
        return trainerService.updateTrainer(request);
    }

    public TrainerResponse updateTrainerProfile(String username, String firstName, String lastName, Boolean active) {
        return trainerService.updateTrainerProfile(username, firstName, lastName, active);
    }

    public void activateTrainer(Integer id) {
        trainerService.activateTrainer(id);
    }

    public void deactivateTrainer(Integer id) {
        trainerService.deactivateTrainer(id);
    }

    public void deleteTrainer(Integer id) {
        trainerService.deleteTrainer(id);
    }

    public TrainingResponse createTraining(CreateTrainingRequest request) {
        return trainingService.createTraining(request);
    }

    public TrainingResponse getTraining(Integer id) {
        return trainingService.getTraining(id);
    }

    public List<TrainingResponse> getAllTrainings() {
        return trainingService.getAllTrainings();
    }

    public List<TrainingTypeDao.Entry> getTrainingTypes() {
        return trainingService.getTrainingTypes();
    }

    public List<TrainingResponse> findTraineeTrainings(TraineeTrainingFilter filter) {
        return trainingService.findTraineeTrainings(filter);
    }

    public List<TrainingResponse> findTrainerTrainings(TrainerTrainingFilter filter) {
        return trainingService.findTrainerTrainings(filter);
    }

    public TrainingResponse updateTraining(UpdateTrainingRequest request) {
        return trainingService.updateTraining(request);
    }

    public void deleteTraining(Integer id) {
        trainingService.deleteTraining(id);
    }
}
