package com.epam.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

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
        context = new AnnotationConfigApplicationContext();
        context.getEnvironment().setActiveProfiles("in-memory");
        context.register(AppConfig.class);
        context.refresh();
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
        var trainee = trainees.createTrainee(new CreateTraineeRequest("John", "Smith", null, "Gym"));
        var trainer = trainers.createTrainer(new CreateTrainerRequest("john", "smith", TrainingType.YOGA));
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
        var trainee = trainees.createTrainee(new CreateTraineeRequest("John", "Smith", null, "Gym"));
        var trainer = trainers.createTrainer(new CreateTrainerRequest("Jane", "Smith", TrainingType.YOGA));

        var unchanged = trainees.updateTrainee(
            new UpdateTraineeRequest(trainee.userId(), "John", "Smith", null, "Gym")
        );
        assertEquals("John.Smith", unchanged.userName());
        var renamed = trainers.updateTrainer(
            new UpdateTrainerRequest(trainer.userId(), "John", "Smith", TrainingType.WEIGHTS)
        );
        assertEquals("John.Smith1", renamed.userName());
        assertEquals(TrainingType.WEIGHTS, trainers.getTrainer(trainer.userId()).specialization());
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
            new CreateTrainingRequest(10, List.of(0), 2, "Yoga", TrainingType.YOGA, null, 1000L)
        );
        assertEquals(List.of(0), created.traineeIds());
        assertEquals(2, created.trainerId());
        assertEquals(2, trainings.getAllTrainings().size());

        assertThrows(EntityNotFoundException.class, () -> trainings.updateTraining(
            new UpdateTrainingRequest(10, List.of(0, 999), 2, "Changed", TrainingType.WEIGHTS, null, 2000L)
        ));
        assertEquals("Yoga", trainings.getTraining(10).trainingName());
        assertEquals(List.of(0), trainings.getTraining(10).traineeIds());

        var updated = trainings.updateTraining(
            new UpdateTrainingRequest(10, List.of(0), 2, "Changed", TrainingType.WEIGHTS, null, 2000L)
        );
        assertEquals("Changed", updated.trainingName());
        trainings.deleteTraining(10);
        assertThrows(EntityNotFoundException.class, () -> trainings.getTraining(10));
        assertThrows(EntityNotFoundException.class, () -> trainings.createTraining(
            new CreateTrainingRequest(11, List.of(0), 999, "Missing trainer", TrainingType.YOGA, null, 1000L)
        ));
    }

    @Test
    void managesMultipleTraineesAndProtectsEachFromDeletion() {
        var second = trainees.createTrainee(new CreateTraineeRequest("Sam", "Jones", null, "Gym"));
        var created = trainings.createTraining(
            new CreateTrainingRequest(10, List.of(0, second.userId()), 2, "Group", TrainingType.YOGA, null, 1000L)
        );
        assertEquals(List.of(0, second.userId()), created.traineeIds());
        assertThrows(IllegalStateException.class, () -> trainees.deleteTrainee(second.userId()));

        var updated = trainings.updateTraining(
            new UpdateTrainingRequest(10, List.of(second.userId()), 2, "Group", TrainingType.YOGA, null, 1000L)
        );
        assertEquals(List.of(second.userId()), updated.traineeIds());
        assertEquals(List.of(second.userId()), trainings.getTraining(10).traineeIds());
        assertThrows(IllegalStateException.class, () -> trainees.deleteTrainee(second.userId()));
        trainings.deleteTraining(10);
        trainees.deleteTrainee(second.userId());
        assertThrows(IllegalStateException.class, () -> trainees.deleteTrainee(0));
    }

    @Test
    void rejectsInvalidParticipantsWithoutChangingTraining() {
        trainings.createTraining(new CreateTrainingRequest(10, List.of(0), 2, "Original", TrainingType.YOGA, null, 1000L));
        for (var ids : Arrays.asList(null, List.<Integer>of(), List.of(0, 0), Arrays.asList(0, null))) {
            assertThrows(IllegalArgumentException.class, () -> trainings.createTraining(
                new CreateTrainingRequest(11, ids, 2, "Invalid", TrainingType.YOGA, null, 1000L)
            ));
            assertThrows(IllegalArgumentException.class, () -> trainings.updateTraining(
                new UpdateTrainingRequest(10, ids, 2, "Invalid", TrainingType.YOGA, null, 1000L)
            ));
        }
        assertEquals("Original", trainings.getTraining(10).trainingName());
        assertEquals(List.of(0), trainings.getTraining(10).traineeIds());
        assertThrows(EntityNotFoundException.class, () -> trainings.createTraining(
            new CreateTrainingRequest(11, List.of(0, 999), 2, "Missing", TrainingType.YOGA, null, 1000L)
        ));
        assertThrows(EntityNotFoundException.class, () -> trainings.getTraining(11));
    }
}
