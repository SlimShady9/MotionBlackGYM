package com.epam.facade;

import java.util.List;

import com.epam.dto.request.CreateTraineeRequest;
import com.epam.dto.request.CreateTrainerRequest;
import com.epam.dto.request.CreateTrainingRequest;
import com.epam.dto.request.UpdateTraineeRequest;
import com.epam.dto.request.UpdateTrainerRequest;
import com.epam.dto.request.UpdateTrainingRequest;
import com.epam.dto.response.CreatedUserResponse;
import com.epam.dto.response.TraineeResponse;
import com.epam.dto.response.TrainerResponse;
import com.epam.dto.response.TrainingResponse;
import com.epam.service.TraineeService;
import com.epam.service.TrainerService;
import com.epam.service.TrainingService;

public class GymFacade {

    private final TraineeService traineeService;
    private final TrainerService trainerService;
    private final TrainingService trainingService;

    public GymFacade(
        TraineeService traineeService,
        TrainerService trainerService,
        TrainingService trainingService
    ) {
        this.traineeService = traineeService;
        this.trainerService = trainerService;
        this.trainingService = trainingService;
    }

    public CreatedUserResponse createTrainee(CreateTraineeRequest request) {
        return traineeService.createTrainee(request);
    }

    public TraineeResponse getTrainee(Integer id) {
        return traineeService.getTrainee(id);
    }

    public List<TraineeResponse> getAllTrainees() {
        return traineeService.getAllTrainees();
    }

    public TraineeResponse updateTrainee(UpdateTraineeRequest request) {
        return traineeService.updateTrainee(request);
    }

    public void deleteTrainee(Integer id) {
        traineeService.deleteTrainee(id);
    }

    public CreatedUserResponse createTrainer(CreateTrainerRequest request) {
        return trainerService.createTrainer(request);
    }

    public TrainerResponse getTrainer(Integer id) {
        return trainerService.getTrainer(id);
    }

    public List<TrainerResponse> getAllTrainers() {
        return trainerService.getAllTrainers();
    }

    public TrainerResponse updateTrainer(UpdateTrainerRequest request) {
        return trainerService.updateTrainer(request);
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

    public TrainingResponse updateTraining(UpdateTrainingRequest request) {
        return trainingService.updateTraining(request);
    }

    public void deleteTraining(Integer id) {
        trainingService.deleteTraining(id);
    }
}
