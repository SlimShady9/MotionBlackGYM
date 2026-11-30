package com.epam.service;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import com.epam.dao.TraineeDao;
import com.epam.dao.TrainerDao;
import com.epam.dao.TrainingDao;
import com.epam.domain.Trainee;
import com.epam.domain.Trainer;
import com.epam.domain.Training;
import com.epam.domain.exeception.EntityNotFoundException;
import com.epam.dto.request.CreateTrainingRequest;
import com.epam.dto.request.UpdateTrainingRequest;
import com.epam.dto.response.TrainingResponse;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Transactional
public class TrainingService {

    private TrainingDao trainingDao;
    private TraineeDao traineeDao;
    private TrainerDao trainerDao;

    public TrainingResponse createTraining(CreateTrainingRequest request) {
        Objects.requireNonNull(request, "Training request must not be null");
        if (request.trainingType() == null) {
            throw new IllegalArgumentException("Training type must not be null");
        }
        var trainees = findTrainees(request.traineeIds());
        var trainer = findTrainer(request.trainerId());
        var training = request.toEntity(trainees, trainer);
        trainingDao.save(training);
        log.info("Created training with id {}", training.getTrainingId());
        return TrainingResponse.fromEntity(training);
    }

    public TrainingResponse getTraining(Integer id) {
        log.debug("Getting training with id {}", id);
        return TrainingResponse.fromEntity(findTraining(id));
    }

    public List<TrainingResponse> getAllTrainings() {
        log.debug("Getting all trainings");
        return trainingDao.getAll().stream().map(TrainingResponse::fromEntity).toList();
    }

    public TrainingResponse updateTraining(UpdateTrainingRequest request) {
        Objects.requireNonNull(request, "Training request must not be null");
        if (request.trainingType() == null) {
            throw new IllegalArgumentException("Training type must not be null");
        }
        var training = findTraining(request.trainingId());
        var trainees = findTrainees(request.traineeIds());
        var trainer = findTrainer(request.trainerId());
        request.applyTo(training, trainees, trainer);
        trainingDao.update(training);
        log.info("Updated training with id {}", training.getTrainingId());
        return TrainingResponse.fromEntity(training);
    }

    public void deleteTraining(Integer id) {
        trainingDao.delete(findTraining(id));
        log.info("Deleted training with id {}", id);
    }

    private Training findTraining(Integer id) {
        return trainingDao.get(id).orElseThrow(() -> new EntityNotFoundException(Training.class.getName()));
    }

    private List<Trainee> findTrainees(List<Integer> ids) {
        if (ids == null || ids.isEmpty() || ids.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Training must have at least one valid trainee ID");
        }
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new IllegalArgumentException("Training trainee IDs must be unique");
        }
        return ids.stream()
            .map(id -> traineeDao.get(id)
                .orElseThrow(() -> new EntityNotFoundException(Trainee.class.getName())))
            .toList();
    }

    private Trainer findTrainer(Integer id) {
        return trainerDao.get(id).orElseThrow(() -> new EntityNotFoundException(Trainer.class.getName()));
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
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }
}
