package com.epam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.io.support.ResourcePropertySource;
import org.springframework.orm.jpa.EntityManagerFactoryUtils;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.epam.config.AppConfig;
import com.epam.config.DbaConfig;
import com.epam.config.ServiceConfig;
import com.epam.config.StorageDataPostProcessor;
import com.epam.dao.TraineeDao;
import com.epam.dao.TrainerDao;
import com.epam.dao.TrainingDao;
import com.epam.dao.entity.TrainingTypeEntity;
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
import com.zaxxer.hikari.HikariDataSource;

import jakarta.persistence.EntityManagerFactory;

class AppTest {

    @TempDir
    Path tempDir;

    @Test
    void applicationContextLoadsBeansAndInitialStorageData() {
        try (var context = inMemoryContext()) {
            assertNotNull(context.getBean(AppConfig.class));
            assertNotNull(context.getBean(TraineeDao.class));
            assertNotNull(context.getBean(TrainerDao.class));
            assertNotNull(context.getBean(TrainingDao.class));
            assertNotNull(context.getBean(TraineeService.class));
            assertNotNull(context.getBean(GymFacade.class));
            assertNotNull(context.getBean(PasswordGenerator.class));
            assertNotNull(context.getBean(UsernameGenerator.class));
            assertTrue(context.getBeansOfType(DataSource.class).isEmpty());

            var trainees = context.getBean("traineeData", Map.class);
            var trainers = context.getBean("trainerData", Map.class);
            var trainings = context.getBean("trainingData", Map.class);
            assertEquals(1, trainees.size());
            assertEquals(1, trainers.size());
            assertEquals(1, trainings.size());

            var training = (Training) trainings.get(1);
            assertSame(trainees.get(0), training.getTrainees().getFirst());
            assertSame(trainers.get(2), training.getTrainer());
        }
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "DB_INTEGRATION_TESTS", matches = "true")
    void dbaConfigurationConnectsAndClosesItsResources() throws IOException {
        HikariDataSource dataSource;
        EntityManagerFactory factory;
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().setActiveProfiles("dba");
            context.getEnvironment().getPropertySources().addLast(
                new ResourcePropertySource("classpath:application.properties")
            );
            context.register(DbaConfig.class);
            context.refresh();

            dataSource = context.getBean(HikariDataSource.class);
            factory = context.getBean(EntityManagerFactory.class);
            var manager = context.getBean(JpaTransactionManager.class);
            assertSame(factory, manager.getEntityManagerFactory());
            assertTrue(factory.isOpen());
            assertFalse(dataSource.isClosed());

            new TransactionTemplate(manager).executeWithoutResult(status -> {
                var entityManager = EntityManagerFactoryUtils.getTransactionalEntityManager(factory);
                assertNotNull(entityManager);
                assertEquals(1, ((Number) entityManager.createNativeQuery("select 1")
                    .getSingleResult()).intValue());
            });
        }
        assertFalse(factory.isOpen());
        assertTrue(dataSource.isClosed());
    }

    @Test
    void databaseDaosPersistRelationshipsAndRejectMissingReferences() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().setActiveProfiles("dba");
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource(
                "isolatedDatabase",
                Map.of(
                    "db.url", "jdbc:h2:mem:dao_test;DB_CLOSE_DELAY=-1",
                    "db.username", "sa",
                    "db.password", "",
                    "hikari.pool.max-pool-size", "2"
                )
            ));
            context.register(DbaConfig.class, ServiceConfig.class);
            context.refresh();

            var factory = context.getBean(EntityManagerFactory.class);
            var transactions = new TransactionTemplate(context.getBean(JpaTransactionManager.class));
            transactions.executeWithoutResult(status -> {
                var entityManager = EntityManagerFactoryUtils.getTransactionalEntityManager(factory);
                var type = new TrainingTypeEntity();
                type.setTrainingId(1);
                type.setName("YOGA");
                entityManager.persist(type);
            });

            var traineeDao = context.getBean(TraineeDao.class);
            var trainerDao = context.getBean(TrainerDao.class);
            var trainingDao = context.getBean(TrainingDao.class);
            var first = new Trainee();
            first.setFirstName("First");
            first.setAddress("Gym");
            traineeDao.save(first);
            var second = new Trainee();
            second.setFirstName("Second");
            traineeDao.save(second);
            var trainer = new Trainer();
            trainer.setFirstName("Coach");
            trainer.setSpecialization(TrainingType.YOGA);
            trainerDao.save(trainer);
            assertNotNull(first.getUserId());
            assertNotNull(trainer.getUserId());
            assertFalse(first.getUserId().equals(trainer.getUserId()));
            assertEquals("Gym", traineeDao.get(first.getUserId()).orElseThrow().getAddress());
            assertEquals(TrainingType.YOGA, trainerDao.get(trainer.getUserId()).orElseThrow().getSpecialization());

            var training = new Training();
            training.setTrainingId(42);
            training.setTrainees(List.of(second, first));
            training.setTrainer(trainer);
            training.setTrainingType(TrainingType.YOGA);
            training.setTrainingName("Group");
            trainingDao.save(training);
            var loaded = trainingDao.get(42).orElseThrow();
            assertEquals(List.of(second.getUserId(), first.getUserId()),
                loaded.getTrainees().stream().map(Trainee::getUserId).toList());
            loaded.setTrainingName("Updated");
            loaded.setTrainees(List.of(first));
            trainingDao.update(loaded);
            assertEquals("Updated", trainingDao.get(42).orElseThrow().getTrainingName());
            assertEquals(1, trainingDao.get(42).orElseThrow().getTrainees().size());

            loaded.setTrainingName("Uncommitted");
            loaded.setTrainingType(TrainingType.WEIGHTS);
            assertThrows(EntityNotFoundException.class, () -> trainingDao.update(loaded));
            assertEquals("Updated", trainingDao.get(42).orElseThrow().getTrainingName());
            assertEquals(TrainingType.YOGA, trainingDao.get(42).orElseThrow().getTrainingType());
            trainer.setSpecialization(TrainingType.WEIGHTS);
            assertThrows(EntityNotFoundException.class, () -> trainerDao.update(trainer));
            assertEquals(TrainingType.YOGA, trainerDao.get(trainer.getUserId()).orElseThrow().getSpecialization());
            trainingDao.delete(loaded);
            traineeDao.delete(first);
            traineeDao.delete(second);
            trainerDao.delete(trainer);
            assertTrue(trainingDao.getAll().isEmpty());
            assertTrue(traineeDao.getAll().isEmpty());
            assertTrue(trainerDao.getAll().isEmpty());

            var facade = context.getBean(GymFacade.class);
            var createdTrainee = facade.createTrainee(new CreateTraineeRequest("Sam", "Jones", null, "Gym"));
            var createdTrainer = facade.createTrainer(new CreateTrainerRequest("Alex", "Jones", TrainingType.YOGA));
            var unchanged = facade.updateTrainee(new UpdateTraineeRequest(
                createdTrainee.userId(), "Sam", "Jones", null, "Home"
            ));
            assertEquals(createdTrainee.userName(), unchanged.userName());
            assertEquals("Home", facade.getTrainee(createdTrainee.userId()).address());
            facade.createTraining(new CreateTrainingRequest(
                43, List.of(createdTrainee.userId()), createdTrainer.userId(), "Class", TrainingType.YOGA, null, 1000L
            ));
            assertEquals(List.of(createdTrainee.userId()), facade.getTraining(43).traineeIds());
            assertThrows(IllegalStateException.class, () -> facade.deleteTrainee(createdTrainee.userId()));
            facade.deleteTraining(43);
            facade.deleteTrainee(createdTrainee.userId());
            facade.deleteTrainer(createdTrainer.userId());
        }
    }

    @Test
    void facadeDelegatesOperationsToAllServices() {
        try (var context = inMemoryContext()) {
            var facade = context.getBean(GymFacade.class);
            var trainee = facade.createTrainee(new CreateTraineeRequest("Sam", "Jones", null, "Gym"));
            var trainer = facade.createTrainer(new CreateTrainerRequest("Alex", "Jones", TrainingType.YOGA));
            facade.createTraining(new CreateTrainingRequest(
                50, List.of(trainee.userId()), trainer.userId(), "Yoga", TrainingType.YOGA, null, 1000L
            ));

            assertEquals("Sam", facade.getTrainee(trainee.userId()).firstName());
            assertEquals("Alex", facade.getTrainer(trainer.userId()).firstName());
            assertEquals("Yoga", facade.getTraining(50).trainingName());
            assertEquals(2, facade.getAllTrainees().size());
            assertEquals(2, facade.getAllTrainers().size());
            assertEquals(2, facade.getAllTrainings().size());

            assertEquals("Updated", facade.updateTrainee(new UpdateTraineeRequest(
                trainee.userId(), "Updated", "Jones", null, "Gym"
            )).firstName());
            assertEquals("Updated", facade.updateTrainer(new UpdateTrainerRequest(
                trainer.userId(), "Updated", "Jones", TrainingType.WEIGHTS
            )).firstName());
            assertEquals("Weights", facade.updateTraining(new UpdateTrainingRequest(
                50, List.of(trainee.userId()), trainer.userId(), "Weights", TrainingType.WEIGHTS, null, 2000L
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
        try (var context = inMemoryContext()) {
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
            [{"userId": 10, "firstName": "External"}, {"userId": 11, "firstName": "Second"}]
            """);
        var trainers = writeFile("trainers.json", """
            [{"userId": 20, "firstName": "Coach"}]
            """);
        var trainings = writeFile("trainings.json", """
            [{"trainingId": 30, "traineeIds": [10, 11], "trainerId": 20}]
            """);

        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().setActiveProfiles("in-memory");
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
            assertSame(trainee, training.getTrainees().get(0));
            assertSame(context.getBean(TraineeDao.class).get(11).orElseThrow(), training.getTrainees().get(1));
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
            context.getEnvironment().setActiveProfiles("in-memory");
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
            [{"trainingId": 30, "traineeIds": [10], "trainerId": 20}]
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

    @Test
    void rejectsInvalidInitialTrainingParticipants() throws IOException {
        var trainees = writeFile("trainees.json", "[{\"userId\": 10}]");
        var trainers = writeFile("trainers.json", "[{\"userId\": 20}]");
        for (var ids : List.of("[]", "[10,10]", "[10,null]", "null")) {
            var trainings = writeFile("trainings.json",
                "[{\"trainingId\": 30, \"traineeIds\": " + ids + ", \"trainerId\": 20}]");
            var processor = new StorageDataPostProcessor(
                trainees.toUri().toString(), trainers.toUri().toString(), trainings.toUri().toString()
            );
            var storage = new HashMap<Integer, Training>();
            assertThrows(IllegalStateException.class, () ->
                processor.postProcessAfterInitialization(storage, "trainingData")
            );
            assertTrue(storage.isEmpty());
        }
    }

    private AnnotationConfigApplicationContext inMemoryContext() {
        var context = new AnnotationConfigApplicationContext();
        context.getEnvironment().setActiveProfiles("in-memory");
        context.register(AppConfig.class);
        context.refresh();
        return context;
    }

    private Path writeFile(String name, String contents) throws IOException {
        return Files.writeString(tempDir.resolve(name), contents);
    }
}
