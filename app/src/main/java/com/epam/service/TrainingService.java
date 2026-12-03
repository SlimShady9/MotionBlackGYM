package com.epam.service;

import java.util.List;
import java.util.Date;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import com.epam.dao.TraineeDao;
import com.epam.dao.TrainerDao;
import com.epam.dao.TrainingDao;
import com.epam.dao.TrainingTypeDao;
import com.epam.domain.Trainee;
import com.epam.domain.Trainer;
import com.epam.domain.Training;
import com.epam.domain.exeception.EntityNotFoundException;
import com.epam.dto.request.CreateTrainingRequest;
import com.epam.dto.request.UpdateTrainingRequest;
import com.epam.dto.request.TraineeTrainingFilter;
import com.epam.dto.request.TrainerTrainingFilter;
import com.epam.dto.response.TrainingResponse;
import com.epam.service.util.validator.TrainingValidator;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Transactional
public class TrainingService {

    private TrainingDao trainingDao;
    private TraineeDao traineeDao;
    private TrainerDao trainerDao;
    private TrainingTypeDao trainingTypeDao;

    @Transactional(readOnly = true)
    public List<TrainingTypeDao.Entry> getTrainingTypes() {
        return trainingTypeDao.getAll();
    }

    public TrainingResponse createTraining(CreateTrainingRequest request) {
        Objects.requireNonNull(request, "Training request must not be null");
        TrainingValidator.validateTraining(request.trainingName(), request.date(), request.trainingDuration());
        TrainingValidator.validateTrainingType(request.trainingType());
        TrainingValidator.validateTrainerId(request.trainerId());
        var trainees = findTrainees(request.traineeIds());
        var trainer = findTrainer(request.trainerId());
        var training = request.toEntity(trainees, trainer);
        trainingDao.save(training);
        log.info("Created training with id {}", training.getTrainingId());
        return TrainingResponse.fromEntity(training);
    }

    public TrainingResponse getTraining(Integer id) {
        TrainingValidator.validateTrainingId(id);
        log.debug("Getting training with id {}", id);
        return TrainingResponse.fromEntity(findTraining(id));
    }

    public List<TrainingResponse> getAllTrainings() {
        log.debug("Getting all trainings");
        return trainingDao.getAll().stream().map(TrainingResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public List<TrainingResponse> findTraineeTrainings(TraineeTrainingFilter filter) {
        Objects.requireNonNull(filter, "Training filter must not be null");
        validateDates(filter.from(), filter.to());
        var trainee = traineeDao.findByUsername(filter.traineeUsername())
            .orElseThrow(() -> new EntityNotFoundException(Trainee.class.getName()));
        log.debug("Finding trainings for trainee with id {}", trainee.getUserId());
        return trainingDao.findForTrainee(
            trainee.getUserId(), filter.from(), filter.to(), filter.trainerName(), filter.trainingType()
        ).stream()
            .map(TrainingResponse::fromEntity)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<TrainingResponse> findTrainerTrainings(TrainerTrainingFilter filter) {
        Objects.requireNonNull(filter, "Training filter must not be null");
        validateDates(filter.from(), filter.to());
        var trainer = trainerDao.findByUsername(filter.trainerUsername())
            .orElseThrow(() -> new EntityNotFoundException(Trainer.class.getName()));
        log.debug("Finding trainings for trainer with id {}", trainer.getUserId());
        return trainingDao.findForTrainer(
            trainer.getUserId(), filter.from(), filter.to(), filter.traineeName()
        ).stream()
            .map(TrainingResponse::fromEntity)
            .toList();
    }

    private static void validateDates(Date from, Date to) {
        if (from != null && to != null && from.after(to)) {
            throw new IllegalArgumentException("Start date must not be after end date");
        }
    }

    public TrainingResponse updateTraining(UpdateTrainingRequest request) {
        Objects.requireNonNull(request, "Training request must not be null");
        TrainingValidator.validateTrainingId(request.trainingId());
        TrainingValidator.validateTraining(request.trainingName(), request.date(), request.trainingDuration());
        TrainingValidator.validateTrainingType(request.trainingType());
        TrainingValidator.validateTrainerId(request.trainerId());
        var training = findTraining(request.trainingId());
        var trainees = findTrainees(request.traineeIds());
        var trainer = findTrainer(request.trainerId());
        request.applyTo(training, trainees, trainer);
        trainingDao.update(training);
        log.info("Updated training with id {}", training.getTrainingId());
        return TrainingResponse.fromEntity(training);
    }

    public void deleteTraining(Integer id) {
        TrainingValidator.validateTrainingId(id);
        trainingDao.delete(findTraining(id));
        log.info("Deleted training with id {}", id);
    }

    private Training findTraining(Integer id) {
        return trainingDao.get(id).orElseThrow(() -> new EntityNotFoundException(Training.class.getName()));
    }

    private List<Trainee> findTrainees(List<Integer> ids) {
        TrainingValidator.validateTraineeIds(ids);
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

    @Autowired
    public void setTrainingTypeDao(TrainingTypeDao trainingTypeDao) {
        this.trainingTypeDao = trainingTypeDao;
    }
}
