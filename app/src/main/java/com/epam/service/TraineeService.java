package com.epam.service;

import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import com.epam.dao.TraineeDao;
import com.epam.dao.TrainingDao;
import com.epam.domain.Trainee;
import com.epam.domain.exeception.EntityNotFoundException;
import com.epam.dto.request.CreateTraineeRequest;
import com.epam.dto.request.UpdateTraineeRequest;
import com.epam.dto.response.CreatedUserResponse;
import com.epam.dto.response.TraineeResponse;
import com.epam.service.util.PasswordGenerator;
import com.epam.service.util.UsernameGenerator;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Transactional
public class TraineeService {

    private TraineeDao traineeDao;
    private TrainingDao trainingDao;
    private PasswordGenerator passwordGenerator;
    private UsernameGenerator usernameGenerator;

    public CreatedUserResponse createTrainee(CreateTraineeRequest request) {
        Objects.requireNonNull(request, "Trainee request must not be null");
        var username = usernameGenerator.generateUsername(request.firstName(), request.lastName());
        var password = passwordGenerator.generatePassword();
        var trainee = request.toEntity();
        trainee.setUserName(username);
        trainee.setIsActive(true);
        traineeDao.save(trainee);
        log.info("Created trainee with id {}", trainee.getUserId());
        return new CreatedUserResponse(trainee.getUserId(), username, password);
    }

    public TraineeResponse getTrainee(Integer id) {
        log.debug("Getting trainee with id {}", id);
        return TraineeResponse.fromEntity(findTrainee(id));
    }

    public List<TraineeResponse> getAllTrainees() {
        log.debug("Getting all trainees");
        return traineeDao.getAll().stream().map(TraineeResponse::fromEntity).toList();
    }

    public TraineeResponse updateTrainee(UpdateTraineeRequest request) {
        Objects.requireNonNull(request, "Trainee request must not be null");
        var trainee = findTrainee(request.userId());
        var username = usernameGenerator.generateUsername(request.firstName(), request.lastName(), trainee);
        request.applyTo(trainee);
        trainee.setUserName(username);
        traineeDao.update(trainee);
        log.info("Updated trainee with id {}", trainee.getUserId());
        return TraineeResponse.fromEntity(trainee);
    }

    public void deleteTrainee(Integer id) {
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

    private Trainee findTrainee(Integer id) {
        return traineeDao.get(id).orElseThrow(() -> new EntityNotFoundException(Trainee.class.getName()));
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
    public void setPasswordGenerator(PasswordGenerator passwordGenerator) {
        this.passwordGenerator = passwordGenerator;
    }

    @Autowired
    public void setUsernameGenerator(UsernameGenerator usernameGenerator) {
        this.usernameGenerator = usernameGenerator;
    }

}
