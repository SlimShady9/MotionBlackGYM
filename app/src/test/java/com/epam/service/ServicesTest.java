package com.epam.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import com.epam.config.AppConfig;
import com.epam.dao.TraineeDao;
import com.epam.dao.TrainerDao;
import com.epam.domain.TrainingType;
import com.epam.domain.exeception.EntityNotFoundException;
import com.epam.dto.request.CreateTraineeRequest;
import com.epam.dto.request.CreateTrainerRequest;
import com.epam.dto.request.CreateTrainingRequest;
import com.epam.dto.request.UpdateTraineeRequest;
import com.epam.dto.request.UpdateTrainerRequest;
import com.epam.dto.request.UpdateTrainingRequest;

class ServicesTest {

    private AnnotationConfigApplicationContext context;
    private TraineeService trainees;
    private TrainerService trainers;
    private TrainingService trainings;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigApplicationContext(AppConfig.class);
        trainees = context.getBean(TraineeService.class);
        trainers = context.getBean(TrainerService.class);
        trainings = context.getBean(TrainingService.class);
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    void createsUsersWithUniqueUsernamesAndHashedPasswords() {
        var trainee = trainees.createTrainee(new CreateTraineeRequest("John", "Smith", TrainingType.YOGA));
        var trainer = trainers.createTrainer(new CreateTrainerRequest("john", "smith", null, "Gym"));
        var savedTrainee = context.getBean(TraineeDao.class).get(trainee.userId()).orElseThrow();
        var savedTrainer = context.getBean(TrainerDao.class).get(trainer.userId()).orElseThrow();

        assertEquals("John.Smith", trainee.userName());
        assertEquals("john.smith1", trainer.userName());
        assertNotEquals(trainee.userId(), trainer.userId());
        assertEquals(10, trainee.password().length());
        assertEquals(10, trainer.password().length());
        assertNull(savedTrainee.getPassword());
        assertNull(savedTrainer.getPassword());
        assertTrue(trainees.getTrainee(trainee.userId()).isActive());
        assertTrue(trainers.getTrainer(trainer.userId()).isActive());
        assertFalse(trainee.toString().contains(trainee.password()));
    }

    @Test
    void updatesUsersWithoutCollidingWithTheirOwnUsername() {
        var trainee = trainees.createTrainee(new CreateTraineeRequest("John", "Smith", TrainingType.YOGA));
        var trainer = trainers.createTrainer(new CreateTrainerRequest("Jane", "Smith", null, "Gym"));

        var unchanged = trainees.updateTrainee(
            new UpdateTraineeRequest(trainee.userId(), "John", "Smith", TrainingType.WEIGHTS)
        );
        assertEquals("John.Smith", unchanged.userName());
        var renamed = trainers.updateTrainer(
            new UpdateTrainerRequest(trainer.userId(), "John", "Smith", null, "New gym")
        );
        assertEquals("John.Smith1", renamed.userName());
        assertEquals("New gym", trainers.getTrainer(trainer.userId()).address());
        assertEquals(2, trainees.getAllTrainees().size());
        assertEquals(2, trainers.getAllTrainers().size());
    }

    @Test
    void preventsDeletingUsersWithTrainings() {
        assertThrows(IllegalStateException.class, () -> trainees.deleteTrainee(0));
        assertThrows(IllegalStateException.class, () -> trainers.deleteTrainer(2));

        trainings.deleteTraining(1);
        trainees.deleteTrainee(0);
        trainers.deleteTrainer(2);
        assertThrows(EntityNotFoundException.class, () -> trainees.getTrainee(0));
        assertThrows(EntityNotFoundException.class, () -> trainers.getTrainer(2));
    }

    @Test
    void supportsTrainingCrudAndRejectsMissingReferencesWithoutModifyingTraining() {
        var created = trainings.createTraining(
            new CreateTrainingRequest(10, 0, 2, "Yoga", TrainingType.YOGA, null, 1000L)
        );
        assertEquals(0, created.traineeId());
        assertEquals(2, created.trainerId());
        assertEquals(2, trainings.getAllTrainings().size());

        assertThrows(EntityNotFoundException.class, () -> trainings.updateTraining(
            new UpdateTrainingRequest(10, 999, 2, "Changed", TrainingType.WEIGHTS, null, 2000L)
        ));
        assertEquals("Yoga", trainings.getTraining(10).trainingName());

        var updated = trainings.updateTraining(
            new UpdateTrainingRequest(10, 0, 2, "Changed", TrainingType.WEIGHTS, null, 2000L)
        );
        assertEquals("Changed", updated.trainingName());
        trainings.deleteTraining(10);
        assertThrows(EntityNotFoundException.class, () -> trainings.getTraining(10));
        assertThrows(EntityNotFoundException.class, () -> trainings.createTraining(
            new CreateTrainingRequest(11, 0, 999, "Missing trainer", TrainingType.YOGA, null, 1000L)
        ));
    }
}
