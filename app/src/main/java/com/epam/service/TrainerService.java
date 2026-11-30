package com.epam.service;

import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import com.epam.dao.TrainerDao;
import com.epam.dao.TrainingDao;
import com.epam.domain.Trainer;
import com.epam.domain.exeception.EntityNotFoundException;
import com.epam.dto.request.CreateTrainerRequest;
import com.epam.dto.request.UpdateTrainerRequest;
import com.epam.dto.response.CreatedUserResponse;
import com.epam.dto.response.TrainerResponse;
import com.epam.service.util.PasswordGenerator;
import com.epam.service.util.UsernameGenerator;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Transactional
public class TrainerService {

    private TrainerDao trainerDao;
    private TrainingDao trainingDao;
    private PasswordGenerator passwordGenerator;
    private UsernameGenerator usernameGenerator;

    public CreatedUserResponse createTrainer(CreateTrainerRequest request) {
        Objects.requireNonNull(request, "Trainer request must not be null");
        if (request.specialization() == null) {
            throw new IllegalArgumentException("Trainer specialization must not be null");
        }
        var username = usernameGenerator.generateUsername(request.firstName(), request.lastName());
        var password = passwordGenerator.generatePassword();
        var trainer = request.toEntity();
        trainer.setUserName(username);
        trainer.setIsActive(true);
        trainerDao.save(trainer);
        log.info("Created trainer with id {}", trainer.getUserId());
        return new CreatedUserResponse(trainer.getUserId(), username, password);
    }

    public TrainerResponse getTrainer(Integer id) {
        log.debug("Getting trainer with id {}", id);
        return TrainerResponse.fromEntity(findTrainer(id));
    }

    public List<TrainerResponse> getAllTrainers() {
        log.debug("Getting all trainers");
        return trainerDao.getAll().stream().map(TrainerResponse::fromEntity).toList();
    }

    public TrainerResponse updateTrainer(UpdateTrainerRequest request) {
        Objects.requireNonNull(request, "Trainer request must not be null");
        if (request.specialization() == null) {
            throw new IllegalArgumentException("Trainer specialization must not be null");
        }
        var trainer = findTrainer(request.userId());
        var username = usernameGenerator.generateUsername(request.firstName(), request.lastName(), trainer);
        request.applyTo(trainer);
        trainer.setUserName(username);
        trainerDao.update(trainer);
        log.info("Updated trainer with id {}", trainer.getUserId());
        return TrainerResponse.fromEntity(trainer);
    }

    public void deleteTrainer(Integer id) {
        var trainer = findTrainer(id);
        if (trainingDao.getAll().stream().anyMatch(training ->
            training.getTrainer() != null && Objects.equals(id, training.getTrainer().getUserId())
        )) {
            log.warn("Cannot delete trainer with id {}: trainings exist", id);
            throw new IllegalStateException("Cannot delete trainer with associated trainings: " + id);
        }
        trainerDao.delete(trainer);
        log.info("Deleted trainer with id {}", id);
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
    public void setPasswordGenerator(PasswordGenerator passwordGenerator) {
        this.passwordGenerator = passwordGenerator;
    }

    @Autowired
    public void setUsernameGenerator(UsernameGenerator usernameGenerator) {
        this.usernameGenerator = usernameGenerator;
    }

}
