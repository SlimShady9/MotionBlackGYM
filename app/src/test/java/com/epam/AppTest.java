package com.epam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;

import com.epam.config.AppConfig;
import com.epam.config.StorageDataPostProcessor;
import com.epam.dao.TraineeDao;
import com.epam.dao.TrainerDao;
import com.epam.dao.TrainingDao;
import com.epam.domain.Trainee;
import com.epam.domain.Trainer;
import com.epam.domain.Training;
import com.epam.domain.TrainingType;
import com.epam.domain.exeception.EntityNotFoundException;
import com.epam.dto.request.CreateTraineeRequest;
import com.epam.dto.request.CreateTrainerRequest;
import com.epam.dto.request.CreateTrainingRequest;
import com.epam.dto.request.UpdateTraineeRequest;
import com.epam.dto.request.UpdateTrainerRequest;
import com.epam.dto.request.UpdateTrainingRequest;
import com.epam.facade.GymFacade;
import com.epam.service.TraineeService;
import com.epam.service.util.PasswordGenerator;
import com.epam.service.util.UsernameGenerator;

class AppTest {

    @TempDir
    Path tempDir;

    @Test
    void applicationContextLoadsBeansAndInitialStorageData() {
        try (var context = new AnnotationConfigApplicationContext(AppConfig.class)) {
            assertNotNull(context.getBean(AppConfig.class));
            assertNotNull(context.getBean(TraineeDao.class));
            assertNotNull(context.getBean(TrainerDao.class));
            assertNotNull(context.getBean(TrainingDao.class));
            assertNotNull(context.getBean(TraineeService.class));
            assertNotNull(context.getBean(GymFacade.class));
            assertNotNull(context.getBean(PasswordGenerator.class));
            assertNotNull(context.getBean(UsernameGenerator.class));

            var trainees = context.getBean("traineeData", Map.class);
            var trainers = context.getBean("trainerData", Map.class);
            var trainings = context.getBean("trainingData", Map.class);
            assertEquals(1, trainees.size());
            assertEquals(1, trainers.size());
            assertEquals(1, trainings.size());

            var training = (Training) trainings.get(1);
            assertSame(trainees.get(0), training.getTrainee());
            assertSame(trainers.get(2), training.getTrainer());
        }
    }

    @Test
    void facadeDelegatesOperationsToAllServices() {
        try (var context = new AnnotationConfigApplicationContext(AppConfig.class)) {
            var facade = context.getBean(GymFacade.class);
            var trainee = facade.createTrainee(new CreateTraineeRequest("Sam", "Jones", TrainingType.YOGA));
            var trainer = facade.createTrainer(new CreateTrainerRequest("Alex", "Jones", null, "Gym"));
            facade.createTraining(new CreateTrainingRequest(
                50, trainee.userId(), trainer.userId(), "Yoga", TrainingType.YOGA, null, 1000L
            ));

            assertEquals("Sam", facade.getTrainee(trainee.userId()).firstName());
            assertEquals("Alex", facade.getTrainer(trainer.userId()).firstName());
            assertEquals("Yoga", facade.getTraining(50).trainingName());
            assertEquals(2, facade.getAllTrainees().size());
            assertEquals(2, facade.getAllTrainers().size());
            assertEquals(2, facade.getAllTrainings().size());

            assertEquals("Updated", facade.updateTrainee(new UpdateTraineeRequest(
                trainee.userId(), "Updated", "Jones", TrainingType.WEIGHTS
            )).firstName());
            assertEquals("Updated", facade.updateTrainer(new UpdateTrainerRequest(
                trainer.userId(), "Updated", "Jones", null, "Gym"
            )).firstName());
            assertEquals("Weights", facade.updateTraining(new UpdateTrainingRequest(
                50, trainee.userId(), trainer.userId(), "Weights", TrainingType.WEIGHTS, null, 2000L
            )).trainingName());

            assertThrows(IllegalStateException.class, () -> facade.deleteTrainee(trainee.userId()));
            facade.deleteTraining(50);
            facade.deleteTrainee(trainee.userId());
            facade.deleteTrainer(trainer.userId());
            assertThrows(EntityNotFoundException.class, () -> facade.getTraining(50));
            assertThrows(EntityNotFoundException.class, () -> facade.getTrainee(trainee.userId()));
            assertThrows(EntityNotFoundException.class, () -> facade.getTrainer(trainer.userId()));
        }
    }

    @Test
    void daosUseTheirConfiguredBackingMaps() {
        try (var context = new AnnotationConfigApplicationContext(AppConfig.class)) {
            var trainee = new Trainee();
            context.getBean(TraineeDao.class).save(trainee);

            var trainer = new Trainer();
            context.getBean(TrainerDao.class).save(trainer);

            var training = new Training();
            training.setTrainingId(97);
            context.getBean(TrainingDao.class).save(training);

            assertEquals(3, trainee.getUserId());
            assertEquals(4, trainer.getUserId());
            assertSame(trainee, context.getBean("traineeData", Map.class).get(trainee.getUserId()));
            assertSame(trainer, context.getBean("trainerData", Map.class).get(trainer.getUserId()));
            assertSame(training, context.getBean("trainingData", Map.class).get(97));
        }
    }

    @Test
    void loadsConfiguredExternalFilesAndLinksEntities() throws IOException {
        var trainees = writeFile("trainees.json", """
            [{"userId": 10, "firstName": "External"}]
            """);
        var trainers = writeFile("trainers.json", """
            [{"userId": 20, "firstName": "Coach"}]
            """);
        var trainings = writeFile("trainings.json", """
            [{"trainingId": 30, "traineeId": 10, "trainerId": 20}]
            """);

        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource(
                "testPaths",
                Map.of(
                    "storage.trainees-path", trainees.toUri().toString(),
                    "storage.trainers-path", trainers.toUri().toString(),
                    "storage.trainings-path", trainings.toUri().toString()
                )
            ));
            context.register(AppConfig.class);
            context.refresh();

            var trainee = context.getBean(TraineeDao.class).get(10).orElseThrow();
            var trainer = context.getBean(TrainerDao.class).get(20).orElseThrow();
            var training = context.getBean(TrainingDao.class).get(30).orElseThrow();
            assertEquals("External", trainee.getFirstName());
            assertSame(trainee, training.getTrainee());
            assertSame(trainer, training.getTrainer());
        }
    }

    @Test
    void rejectsDuplicateIdsBeforePopulatingStorage() throws IOException {
        var trainees = writeFile("duplicates.json", """
            [{"userId": 10}, {"userId": 10}]
            """);
        var empty = writeFile("empty.json", "[]");
        var processor = new StorageDataPostProcessor(
            trainees.toUri().toString(), empty.toUri().toString(), empty.toUri().toString()
        );
        var storage = new HashMap<Integer, Trainee>();

        var error = assertThrows(
            IllegalStateException.class,
            () -> processor.postProcessAfterInitialization(storage, "traineeData")
        );
        assertTrue(error.getMessage().contains("Duplicate trainee ID"));
        assertTrue(storage.isEmpty());
    }

    @Test
    void duplicateUserIdsPreventContextStartup() throws IOException {
        var trainees = writeFile("trainees.json", """
            [{"userId": 10}]
            """);
        var trainers = writeFile("trainers.json", """
            [{"userId": 10}]
            """);
        var trainings = writeFile("trainings.json", "[]");

        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource(
                "testPaths",
                Map.of(
                    "storage.trainees-path", trainees.toUri().toString(),
                    "storage.trainers-path", trainers.toUri().toString(),
                    "storage.trainings-path", trainings.toUri().toString()
                )
            ));
            context.register(AppConfig.class);

            var error = assertThrows(BeanCreationException.class, context::refresh);
            assertTrue(error.getMostSpecificCause() instanceof IllegalStateException);
            assertEquals(
                "Duplicate user ID across trainee and trainer initial data: 10",
                error.getMostSpecificCause().getMessage()
            );
        }
    }

    @Test
    void duplicateUserIdsDoNotPopulateStorage() throws IOException {
        var trainees = writeFile("trainees.json", """
            [{"userId": 10}]
            """);
        var trainers = writeFile("trainers.json", """
            [{"userId": 10}]
            """);
        var trainings = writeFile("trainings.json", "[]");
        var processor = new StorageDataPostProcessor(
            trainees.toUri().toString(), trainers.toUri().toString(), trainings.toUri().toString()
        );
        var storage = new HashMap<Integer, Trainee>();

        assertThrows(
            IllegalStateException.class,
            () -> processor.postProcessAfterInitialization(storage, "traineeData")
        );
        assertTrue(storage.isEmpty());
    }

    @Test
    void rejectsMissingTrainingReferences() throws IOException {
        var empty = writeFile("empty.json", "[]");
        var trainings = writeFile("trainings.json", """
            [{"trainingId": 30, "traineeId": 10, "trainerId": 20}]
            """);
        var processor = new StorageDataPostProcessor(
            empty.toUri().toString(), empty.toUri().toString(), trainings.toUri().toString()
        );

        var error = assertThrows(
            IllegalStateException.class,
            () -> processor.postProcessAfterInitialization(new HashMap<>(), "trainingData")
        );
        assertTrue(error.getMessage().contains("missing trainee ID: 10"));
    }

    private Path writeFile(String name, String contents) throws IOException {
        return Files.writeString(tempDir.resolve(name), contents);
    }
}
