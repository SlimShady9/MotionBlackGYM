package com.epam.facade;

import java.util.List;

import com.epam.dao.TrainingTypeDao;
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
import com.epam.service.TraineeService;
import com.epam.service.TrainerService;
import com.epam.service.TrainingService;

public class GymFacade {

    private final TraineeService traineeService;
    private final TrainerService trainerService;
    private final TrainingService trainingService;
    private final AuthenticationService authenticationService;

    public GymFacade(
        TraineeService traineeService,
        TrainerService trainerService,
        TrainingService trainingService,
        AuthenticationService authenticationService
    ) {
        this.traineeService = traineeService;
        this.trainerService = trainerService;
        this.trainingService = trainingService;
        this.authenticationService = authenticationService;
    }

    public void changePassword(ChangePasswordRequest request) {
        authenticationService.changePassword(request);
    }

    public CreatedUserResponse createTrainee(CreateTraineeRequest request) {
        return traineeService.createTrainee(request);
    }

    public TraineeResponse getTrainee(Credentials credentials, Integer id) {
        return traineeService.getTrainee(id);
    }

    public TraineeResponse getTraineeByUsername(Credentials credentials, String userName) {
        return traineeService.getTraineeByUsername(userName);
    }

    public List<TraineeResponse> getAllTrainees(Credentials credentials) {
        return traineeService.getAllTrainees();
    }

    public TraineeResponse updateTrainee(Credentials credentials, UpdateTraineeRequest request) {
        return traineeService.updateTrainee(request);
    }

    public TraineeResponse updateTraineeProfile(Credentials credentials, String username, UpdateTraineeRequest request, Boolean active) {
        return traineeService.updateTraineeProfile(username, request, active);
    }

    public List<TraineeResponse> getTraineesAssignedToTrainer(Credentials credentials, String trainerUsername) {
        return traineeService.getTraineesAssignedToTrainer(trainerUsername);
    }

    public void activateTrainee(Credentials credentials, Integer id) {
        traineeService.activateTrainee(id);
    }

    public void deactivateTrainee(Credentials credentials, Integer id) {
        traineeService.deactivateTrainee(id);
    }

    public void deleteTrainee(Credentials credentials, Integer id) {
        traineeService.deleteTrainee(id);
    }

    public void deleteTraineeByUsername(Credentials credentials, String userName) {
        traineeService.deleteTraineeByUsername(userName);
    }

    public List<TrainerResponse> getAssignedTrainers(Credentials credentials, String traineeUsername) {
        return traineeService.getAssignedTrainers(traineeUsername);
    }

    public List<TrainerResponse> getUnassignedTrainers(Credentials credentials, String traineeUsername) {
        return traineeService.getUnassignedTrainers(traineeUsername);
    }

    public void updateAssignedTrainers(Credentials credentials, String traineeUsername, List<String> trainerUsernames) {
        traineeService.updateAssignedTrainers(traineeUsername, trainerUsernames);
    }

    public CreatedUserResponse createTrainer(CreateTrainerRequest request) {
        return trainerService.createTrainer(request);
    }

    public TrainerResponse getTrainer(Credentials credentials, Integer id) {
        return trainerService.getTrainer(id);
    }

    public TrainerResponse getTrainerByUsername(Credentials credentials, String userName) {
        return trainerService.getTrainerByUsername(userName);
    }

    public List<TrainerResponse> getAllTrainers(Credentials credentials) {
        return trainerService.getAllTrainers();
    }

    public TrainerResponse updateTrainer(Credentials credentials, UpdateTrainerRequest request) {
        return trainerService.updateTrainer(request);
    }

    public TrainerResponse updateTrainerProfile(Credentials credentials, String username, String firstName, String lastName, Boolean active) {
        return trainerService.updateTrainerProfile(username, firstName, lastName, active);
    }

    public void activateTrainer(Credentials credentials, Integer id) {
        trainerService.activateTrainer(id);
    }

    public void deactivateTrainer(Credentials credentials, Integer id) {
        trainerService.deactivateTrainer(id);
    }

    public void deleteTrainer(Credentials credentials, Integer id) {
        trainerService.deleteTrainer(id);
    }

    public TrainingResponse createTraining(Credentials credentials, CreateTrainingRequest request) {
        return trainingService.createTraining(request);
    }

    public TrainingResponse getTraining(Credentials credentials, Integer id) {
        return trainingService.getTraining(id);
    }

    public List<TrainingResponse> getAllTrainings(Credentials credentials) {
        return trainingService.getAllTrainings();
    }

    public List<TrainingTypeDao.Entry> getTrainingTypes(Credentials credentials) {
        return trainingService.getTrainingTypes();
    }

    public List<TrainingResponse> findTraineeTrainings(Credentials credentials, TraineeTrainingFilter filter) {
        return trainingService.findTraineeTrainings(filter);
    }

    public List<TrainingResponse> findTrainerTrainings(Credentials credentials, TrainerTrainingFilter filter) {
        return trainingService.findTrainerTrainings(filter);
    }

    public TrainingResponse updateTraining(Credentials credentials, UpdateTrainingRequest request) {
        return trainingService.updateTraining(request);
    }

    public void deleteTraining(Credentials credentials, Integer id) {
        trainingService.deleteTraining(id);
    }
}
