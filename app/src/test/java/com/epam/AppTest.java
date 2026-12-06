package com.epam;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.sql.DataSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.ResourcePropertySource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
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
import com.epam.dao.entity.TraineeEntity;
import com.epam.dao.entity.TrainerEntity;
import com.epam.dao.entity.TrainingEntity;
import com.epam.dao.entity.TrainingTypeEntity;
import com.epam.domain.Trainee;
import com.epam.domain.Trainer;
import com.epam.domain.Training;
import com.epam.domain.TrainingType;
import com.epam.domain.exeception.EntityNotFoundException;
import com.epam.domain.exeception.InvalidCredentialsExcepcion;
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
import com.epam.facade.GymFacade;
import com.epam.service.AuthenticationService;
import com.epam.service.TraineeService;
import com.epam.service.TrainerService;
import com.epam.service.util.PasswordGenerator;
import com.epam.service.util.PasswordHasher;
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
            assertNotNull(context.getBean(PasswordHasher.class));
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
    void trainingTypeScriptLoadsTheCompleteCatalog() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().setActiveProfiles("dba");
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource(
                "isolatedCatalog",
                Map.of(
                    "db.url", "jdbc:h2:mem:catalog_" + UUID.randomUUID(),
                    "db.username", "sa",
                    "db.password", "",
                    "hikari.pool.max-pool-size", "2"
                )
            ));
            context.register(DbaConfig.class);
            context.refresh();

            var dataSource = context.getBean(DataSource.class);
            new ResourceDatabasePopulator(new ClassPathResource("db/training-type-data.sql")).execute(dataSource);
            var names = new JdbcTemplate(dataSource).queryForList(
                "select name from TrainingTypeEntity order by name", String.class
            );
            var expected = Arrays.stream(TrainingType.values()).map(Enum::name).sorted().toList();
            assertEquals(expected, names);
        }
    }

    @Nested
    class DatabasePersistenceTests {

        private AnnotationConfigApplicationContext context;
        private TraineeDao traineeDao;
        private TrainerDao trainerDao;
        private TrainingDao trainingDao;
        private Integer firstId;
        private Integer secondId;
        private Integer trainerId;
        private Integer trainingId;

        @BeforeEach
        void setUp() {
            context = new AnnotationConfigApplicationContext();
            context.getEnvironment().setActiveProfiles("dba");
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource(
                "isolatedDatabase",
                Map.of(
                    "db.url", "jdbc:h2:mem:dao_" + UUID.randomUUID(),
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

                var first = new TraineeEntity();
                first.setFirstName("First");
                first.setLastName("Trainee");
                first.setUserName("first.trainee");
                first.setPassword("test-hash");
                first.setIsActive(true);
                first.setAddress("Gym");
                entityManager.persist(first);

                var second = new TraineeEntity();
                second.setFirstName("Second");
                second.setLastName("Trainee");
                second.setUserName("second.trainee");
                second.setPassword("test-hash");
                second.setIsActive(true);
                entityManager.persist(second);

                var trainer = new TrainerEntity();
                trainer.setFirstName("Coach");
                trainer.setLastName("Trainer");
                trainer.setUserName("coach.trainer");
                trainer.setPassword("test-hash");
                trainer.setIsActive(true);
                trainer.setSpecialization(type);
                entityManager.persist(trainer);

                var training = new TrainingEntity();
                training.setTrainees(List.of(second, first));
                training.setTrainer(trainer);
                training.setTrainingType(type);
                training.setTrainingName("Group");
                training.setTrainingDate(new Date(0));
                training.setTrainingDuration(900000L);
                entityManager.persist(training);

                firstId = first.getUserId();
                secondId = second.getUserId();
                trainerId = trainer.getUserId();
                trainingId = training.getTrainingId();
            });

            traineeDao = context.getBean(TraineeDao.class);
            trainerDao = context.getBean(TrainerDao.class);
            trainingDao = context.getBean(TrainingDao.class);
        }

        @AfterEach
        void tearDown() {
            if (context != null) {
                context.close();
            }
        }

        @Test
        void readsUsersAndTrainingRelationships() {
            assertNotNull(firstId);
            assertNotNull(trainerId);
            assertFalse(firstId.equals(trainerId));
            assertEquals("Gym", traineeDao.get(firstId).orElseThrow().getAddress());
            assertEquals(TrainingType.YOGA, trainerDao.get(trainerId).orElseThrow().getSpecialization());
            var loaded = trainingDao.get(trainingId).orElseThrow();
            assertEquals(List.of(secondId, firstId),
                loaded.getTrainees().stream().map(Trainee::getUserId).toList());
        }

        @Test
        void findsTraineesByUsername() {
            var found = traineeDao.findByUsername("first.trainee").orElseThrow();
            assertEquals(firstId, found.getUserId());
            assertEquals("Gym", found.getAddress());
            assertTrue(traineeDao.findByUsername("missing.trainee").isEmpty());
            assertThrows(IllegalArgumentException.class, () -> traineeDao.findByUsername(null));
            assertThrows(IllegalArgumentException.class, () -> traineeDao.findByUsername(" \t"));
        }

        @Test
        void findsTrainersByUsername() {
            var found = trainerDao.findByUsername("coach.trainer").orElseThrow();
            assertEquals(trainerId, found.getUserId());
            assertEquals(TrainingType.YOGA, found.getSpecialization());
            assertTrue(trainerDao.findByUsername("missing.trainer").isEmpty());
            assertThrows(IllegalArgumentException.class, () -> trainerDao.findByUsername(null));
            assertThrows(IllegalArgumentException.class, () -> trainerDao.findByUsername(" \t"));
        }

        @Test
        void authenticatesProfilesAndRejectsInactiveProfilesInDatabase() {
            var authentication = context.getBean(AuthenticationService.class);
            var trainees = context.getBean(TraineeService.class);
            var trainers = context.getBean(TrainerService.class);
            var trainee = trainees.createTrainee(new CreateTraineeRequest("Sam", "Jones", null, "Gym"));
            var trainer = trainers.createTrainer(new CreateTrainerRequest("Alex", "Jones", TrainingType.YOGA));

            assertDoesNotThrow(() -> authentication.validateCredentials(trainee.userName(), trainee.password()));
            assertDoesNotThrow(() -> authentication.validateCredentials(trainer.userName(), trainer.password()));
            assertThrows(InvalidCredentialsExcepcion.class,
                () -> authentication.validateCredentials(trainee.userName(), trainee.password() + "incorrect"));
            assertThrows(InvalidCredentialsExcepcion.class,
                () -> authentication.validateCredentials(trainer.userName(), trainer.password() + "incorrect"));
            assertThrows(InvalidCredentialsExcepcion.class,
                () -> authentication.validateCredentials("missing.user", "incorrect"));

            trainees.deactivateTrainee(trainee.userId());
            trainers.deactivateTrainer(trainer.userId());
            assertThrows(IllegalStateException.class,
                () -> authentication.validateCredentials(trainee.userName(), trainee.password()));
            assertThrows(IllegalStateException.class,
                () -> authentication.validateCredentials(trainer.userName(), trainer.password()));
            trainees.activateTrainee(trainee.userId());
            trainers.activateTrainer(trainer.userId());
            assertDoesNotThrow(() -> authentication.validateCredentials(trainee.userName(), trainee.password()));
            assertDoesNotThrow(() -> authentication.validateCredentials(trainer.userName(), trainer.password()));
        }

        @Test
        void facadeChangesPasswordsForBothProfilesInDatabase() {
            var authentication = context.getBean(AuthenticationService.class);
            var facade = context.getBean(GymFacade.class);
            var trainee = facade.createTrainee(new CreateTraineeRequest("Sam", "Jones", null, "Gym"));
            var trainer = facade.createTrainer(new CreateTrainerRequest("Alex", "Jones", TrainingType.YOGA));

            assertThrows(InvalidCredentialsExcepcion.class,
                () -> facade.changePassword(new ChangePasswordRequest(trainee.userName(), "wrong", "new-trainee")));
            assertThrows(InvalidCredentialsExcepcion.class,
                () -> facade.changePassword(new ChangePasswordRequest(trainer.userName(), "wrong", "new-trainer")));
            assertDoesNotThrow(() -> authentication.validateCredentials(trainee.userName(), trainee.password()));
            assertDoesNotThrow(() -> authentication.validateCredentials(trainer.userName(), trainer.password()));

            facade.changePassword(new ChangePasswordRequest(trainee.userName(), trainee.password(), "new-trainee"));
            facade.changePassword(new ChangePasswordRequest(trainer.userName(), trainer.password(), "new-trainer"));
            assertThrows(InvalidCredentialsExcepcion.class, () -> facade.getAllTrainees(
                new Credentials(trainee.userName(), trainee.password())
            ));
            assertEquals(trainee.userId(), facade.getTrainee(
                new Credentials(trainee.userName(), "new-trainee"), trainee.userId()).userId());
            assertEquals(trainer.userId(), facade.getTrainer(
                new Credentials(trainer.userName(), "new-trainer"), trainer.userId()).userId());
            assertThrows(InvalidCredentialsExcepcion.class,
                () -> authentication.validateCredentials(trainee.userName(), trainee.password()));
            assertThrows(InvalidCredentialsExcepcion.class,
                () -> authentication.validateCredentials(trainer.userName(), trainer.password()));
            assertDoesNotThrow(() -> authentication.validateCredentials(trainee.userName(), "new-trainee"));
            assertDoesNotThrow(() -> authentication.validateCredentials(trainer.userName(), "new-trainer"));
        }

        @Test
        void persistsTrainerStatusTransitions() {
            var service = context.getBean(TrainerService.class);

            assertThrows(IllegalStateException.class, () -> service.activateTrainer(trainerId));
            service.deactivateTrainer(trainerId);
            assertFalse(trainerDao.get(trainerId).orElseThrow().getIsActive());
            assertThrows(IllegalStateException.class, () -> service.deactivateTrainer(trainerId));
            assertFalse(trainerDao.get(trainerId).orElseThrow().getIsActive());
            service.activateTrainer(trainerId);
            assertTrue(trainerDao.get(trainerId).orElseThrow().getIsActive());
        }

        @Test
        void facadePersistsTraineeAndTrainerStatusTransitions() {
            var facade = context.getBean(GymFacade.class);
            var user = facade.createTrainee(new CreateTraineeRequest("Auth", "User", null, null));
            var credentials = new Credentials(user.userName(), user.password());

            assertThrows(IllegalStateException.class, () -> facade.activateTrainee(credentials, firstId));
            assertThrows(IllegalStateException.class, () -> facade.activateTrainer(credentials, trainerId));
            facade.deactivateTrainee(credentials, firstId);
            facade.deactivateTrainer(credentials, trainerId);
            assertFalse(traineeDao.get(firstId).orElseThrow().getIsActive());
            assertFalse(trainerDao.get(trainerId).orElseThrow().getIsActive());
            assertThrows(IllegalStateException.class, () -> facade.deactivateTrainee(credentials, firstId));
            assertThrows(IllegalStateException.class, () -> facade.deactivateTrainer(credentials, trainerId));
            facade.activateTrainee(credentials, firstId);
            facade.activateTrainer(credentials, trainerId);
            assertTrue(traineeDao.get(firstId).orElseThrow().getIsActive());
            assertTrue(trainerDao.get(trainerId).orElseThrow().getIsActive());
        }

        @Test
        void facadeRequiresCredentialsInDatabase() {
            var facade = context.getBean(GymFacade.class);
            var trainee = facade.createTrainee(new CreateTraineeRequest("Auth", "Trainee", null, null));
            var trainer = facade.createTrainer(new CreateTrainerRequest("Auth", "Trainer", TrainingType.YOGA));
            var credentials = new Credentials(trainee.userName(), trainee.password());
            assertFacadeRejectsInvalidCredentials(facade, credentials, trainee.userId());
            assertEquals(trainer.userId(), facade.getTrainer(
                new Credentials(trainer.userName(), trainer.password()), trainer.userId()).userId());
            context.getBean(TraineeService.class).deactivateTrainee(trainee.userId());
            assertThrows(IllegalStateException.class, () -> facade.getAllTrainees(credentials));
            assertEquals("Auth", traineeDao.get(trainee.userId()).orElseThrow().getFirstName());
        }

        @Test
        void supportsFiltersAssignmentsAndUsernameDeletionInDatabase() {
            exerciseFiltersAssignmentsAndDeletion(context.getBean(GymFacade.class));
        }

        @Test
        void restReadsDatabaseTrainingTypes() throws Exception {
            var facade = context.getBean(GymFacade.class);
            var user = facade.createTrainee(new CreateTraineeRequest("Http", "User", null, null));
            var credentials = java.util.Base64.getEncoder().encodeToString(
                (user.userName() + ":" + user.password()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            var mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders
                .standaloneSetup(new com.epam.web.GymController(facade))
                .setControllerAdvice(new com.epam.web.ApiExceptionHandler())
                .addFilters(new com.epam.web.RequestFilter(context.getBean(AuthenticationService.class))).build();
            var response = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/api/training-types").header("Authorization", "Basic " + credentials))
                .andReturn().getResponse();
            assertEquals(200, response.getStatus());
            assertTrue(response.getContentAsString().contains("\"name\":\"YOGA\""));
        }

        @Test
        void savesTrainingWithMultipleTrainees() {
            var training = new Training();
            training.setTrainees(List.of(
                traineeDao.get(secondId).orElseThrow(), traineeDao.get(firstId).orElseThrow()
            ));
            training.setTrainer(trainerDao.get(trainerId).orElseThrow());
            training.setTrainingType(TrainingType.YOGA);
            training.setTrainingName("New group");
            training.setDate(new Date(0));
            training.setTrainingDuration(900000L);

            trainingDao.save(training);

            assertNotNull(training.getTrainingId());
            var loaded = trainingDao.get(training.getTrainingId()).orElseThrow();
            assertEquals("New group", loaded.getTrainingName());
            assertEquals(List.of(secondId, firstId),
                loaded.getTrainees().stream().map(Trainee::getUserId).toList());
        }

        @Test
        void updatesTrainingAndRejectsMissingTypes() {
            var loaded = trainingDao.get(trainingId).orElseThrow();
            var first = traineeDao.get(firstId).orElseThrow();
            loaded.setTrainingName("Updated");
            loaded.setTrainees(List.of(first));
            trainingDao.update(loaded);
            assertEquals("Updated", trainingDao.get(trainingId).orElseThrow().getTrainingName());
            assertEquals(1, trainingDao.get(trainingId).orElseThrow().getTrainees().size());

            loaded.setTrainingName("Uncommitted");
            loaded.setTrainingType(TrainingType.WEIGHTS);
            assertThrows(EntityNotFoundException.class, () -> trainingDao.update(loaded));
            assertEquals("Updated", trainingDao.get(trainingId).orElseThrow().getTrainingName());
            assertEquals(TrainingType.YOGA, trainingDao.get(trainingId).orElseThrow().getTrainingType());

            var trainer = trainerDao.get(trainerId).orElseThrow();
            trainer.setSpecialization(TrainingType.WEIGHTS);
            assertThrows(EntityNotFoundException.class, () -> trainerDao.update(trainer));
            assertEquals(TrainingType.YOGA, trainerDao.get(trainerId).orElseThrow().getSpecialization());
        }

        @Test
        void deletesTrainingAndItsUsers() {
            trainingDao.delete(trainingDao.get(trainingId).orElseThrow());
            traineeDao.delete(traineeDao.get(firstId).orElseThrow());
            traineeDao.delete(traineeDao.get(secondId).orElseThrow());
            trainerDao.delete(trainerDao.get(trainerId).orElseThrow());
            assertTrue(trainingDao.getAll().isEmpty());
            assertTrue(traineeDao.getAll().isEmpty());
            assertTrue(trainerDao.getAll().isEmpty());
        }

        @Test
        void facadeCreatesAndUpdatesProfilesAndTraining() {
            var facade = context.getBean(GymFacade.class);
            var createdTrainee = facade.createTrainee(new CreateTraineeRequest("Sam", "Jones", null, "Gym"));
            var createdTrainer = facade.createTrainer(new CreateTrainerRequest("Alex", "Jones", TrainingType.YOGA));
            var authUser = facade.createTrainee(new CreateTraineeRequest("Auth", "User", null, null));
            var credentials = new Credentials(authUser.userName(), authUser.password());
            assertEquals(createdTrainee.userId(), facade.getTraineeByUsername(credentials, createdTrainee.userName()).userId());
            assertEquals(createdTrainer.userId(), facade.getTrainerByUsername(credentials, createdTrainer.userName()).userId());
            assertThrows(EntityNotFoundException.class, () -> facade.getTraineeByUsername(credentials, "missing.trainee"));
            assertThrows(EntityNotFoundException.class, () -> facade.getTrainerByUsername(credentials, "missing.trainer"));
            var passwordHasher = context.getBean(PasswordHasher.class);
            assertTrue(passwordHasher.matches(
                createdTrainee.password(), traineeDao.get(createdTrainee.userId()).orElseThrow().getPassword()
            ));
            assertTrue(passwordHasher.matches(
                createdTrainer.password(), trainerDao.get(createdTrainer.userId()).orElseThrow().getPassword()
            ));
            var unchanged = facade.updateTrainee(credentials, new UpdateTraineeRequest(
                createdTrainee.userId(), "Sam", "Jones", null, "Home"
            ));
            assertEquals(createdTrainee.userName(), unchanged.userName());
            assertEquals("Home", facade.getTrainee(credentials, createdTrainee.userId()).address());
            var createdTraining = facade.createTraining(credentials, new CreateTrainingRequest(
                List.of(createdTrainee.userId()), createdTrainer.userId(), "Class", TrainingType.YOGA, new Date(0), 900000L
            ));
            assertNotNull(createdTraining.trainingId());
            assertEquals(List.of(createdTrainee.userId()), facade.getTraining(credentials, createdTraining.trainingId()).traineeIds());
            assertThrows(IllegalStateException.class, () -> facade.deleteTrainee(credentials, createdTrainee.userId()));
            facade.deleteTraining(credentials, createdTraining.trainingId());
            facade.deleteTrainee(credentials, createdTrainee.userId());
            facade.deleteTrainer(credentials, createdTrainer.userId());
        }
    }

    @Test
    void facadeDelegatesOperationsToAllServices() {
        try (var context = inMemoryContext()) {
            var facade = context.getBean(GymFacade.class);
            var trainee = facade.createTrainee(new CreateTraineeRequest("Sam", "Jones", null, "Gym"));
            var trainer = facade.createTrainer(new CreateTrainerRequest("Alex", "Jones", TrainingType.YOGA));
            var authUser = facade.createTrainee(new CreateTraineeRequest("Auth", "User", null, null));
            var credentials = new Credentials(authUser.userName(), authUser.password());
            assertEquals(trainee.userId(), facade.getTraineeByUsername(credentials, trainee.userName()).userId());
            assertEquals(trainer.userId(), facade.getTrainerByUsername(credentials, trainer.userName()).userId());
            var training = facade.createTraining(credentials, new CreateTrainingRequest(
                List.of(trainee.userId()), trainer.userId(), "Yoga", TrainingType.YOGA, new Date(0), 900000L
            ));

            assertEquals("Sam", facade.getTrainee(credentials, trainee.userId()).firstName());
            assertEquals("Alex", facade.getTrainer(credentials, trainer.userId()).firstName());
            facade.deactivateTrainee(credentials, trainee.userId());
            facade.deactivateTrainer(credentials, trainer.userId());
            assertFalse(facade.getTrainee(credentials, trainee.userId()).isActive());
            assertFalse(facade.getTrainer(credentials, trainer.userId()).isActive());
            facade.activateTrainee(credentials, trainee.userId());
            facade.activateTrainer(credentials, trainer.userId());
            assertTrue(facade.getTrainee(credentials, trainee.userId()).isActive());
            assertTrue(facade.getTrainer(credentials, trainer.userId()).isActive());
            assertEquals("Yoga", facade.getTraining(credentials, training.trainingId()).trainingName());
            assertEquals(3, facade.getAllTrainees(credentials).size());
            assertEquals(2, facade.getAllTrainers(credentials).size());
            assertEquals(2, facade.getAllTrainings(credentials).size());

            assertEquals("Updated", facade.updateTrainee(credentials, new UpdateTraineeRequest(
                trainee.userId(), "Updated", "Jones", null, "Gym"
            )).firstName());
            assertEquals("Updated", facade.updateTrainer(credentials, new UpdateTrainerRequest(
                trainer.userId(), "Updated", "Jones", TrainingType.WEIGHTS
            )).firstName());
            assertEquals("Weights", facade.updateTraining(credentials, new UpdateTrainingRequest(
                training.trainingId(), List.of(trainee.userId()), trainer.userId(), "Weights", TrainingType.WEIGHTS, new Date(0), 1800000L
            )).trainingName());

            assertThrows(IllegalStateException.class, () -> facade.deleteTrainee(credentials, trainee.userId()));
            facade.deleteTraining(credentials, training.trainingId());
            facade.deleteTrainee(credentials, trainee.userId());
            facade.deleteTrainer(credentials, trainer.userId());
            assertThrows(EntityNotFoundException.class, () -> facade.getTraining(credentials, training.trainingId()));
            assertThrows(EntityNotFoundException.class, () -> facade.getTrainee(credentials, trainee.userId()));
            assertThrows(EntityNotFoundException.class, () -> facade.getTrainer(credentials, trainer.userId()));
        }
    }

    @Test
    void facadeRequiresCredentialsInMemory() {
        try (var context = inMemoryContext()) {
            var facade = context.getBean(GymFacade.class);
            var trainee = facade.createTrainee(new CreateTraineeRequest("Auth", "Trainee", null, null));
            var trainer = facade.createTrainer(new CreateTrainerRequest("Auth", "Trainer", TrainingType.YOGA));
            var credentials = new Credentials(trainee.userName(), trainee.password());
            assertFacadeRejectsInvalidCredentials(facade, credentials, trainee.userId());
            assertEquals(trainer.userId(), facade.getTrainer(
                new Credentials(trainer.userName(), trainer.password()), trainer.userId()).userId());
            context.getBean(TraineeService.class).deactivateTrainee(trainee.userId());
            assertThrows(IllegalStateException.class, () -> facade.getAllTrainees(credentials));
            assertEquals("Auth", context.getBean(TraineeDao.class).get(trainee.userId()).orElseThrow().getFirstName());
        }
    }

    @Test
    void supportsFiltersAssignmentsAndUsernameDeletionInMemory() {
        try (var context = inMemoryContext()) {
            exerciseFiltersAssignmentsAndDeletion(context.getBean(GymFacade.class));
        }
    }

    private static void exerciseFiltersAssignmentsAndDeletion(GymFacade facade) {
        var auth = facade.createTrainee(new CreateTraineeRequest("Auth", "User", null, null));
        var credentials = new Credentials(auth.userName(), auth.password());
        var first = facade.createTrainee(new CreateTraineeRequest("Alice", "Rivera", null, null));
        var second = facade.createTrainee(new CreateTraineeRequest("Beatrice", "Stone", null, null));
        var coach = facade.createTrainer(new CreateTrainerRequest("Helen", "Morris", TrainingType.YOGA));
        var spare = facade.createTrainer(new CreateTrainerRequest("Brian", "Jones", TrainingType.YOGA));

        facade.updateAssignedTrainers(credentials, first.userName(), List.of(coach.userName(), spare.userName()));
        assertEquals(2, facade.getAssignedTrainers(credentials, first.userName()).size());
        assertTrue(facade.getUnassignedTrainers(credentials, first.userName()).stream()
            .noneMatch(trainer -> trainer.userId().equals(coach.userId()) || trainer.userId().equals(spare.userId())));
        assertThrows(IllegalArgumentException.class,
            () -> facade.updateAssignedTrainers(credentials, first.userName(), List.of(coach.userName(), coach.userName())));
        assertThrows(EntityNotFoundException.class,
            () -> facade.updateAssignedTrainers(credentials, first.userName(), List.of("missing.trainer")));
        assertEquals(2, facade.getAssignedTrainers(credentials, first.userName()).size());
        facade.updateAssignedTrainers(credentials, first.userName(), List.of(coach.userName()));
        assertTrue(facade.getUnassignedTrainers(credentials, first.userName()).stream()
            .anyMatch(trainer -> trainer.userId().equals(spare.userId())));
        facade.updateAssignedTrainers(credentials, first.userName(), List.of());
        assertTrue(facade.getAssignedTrainers(credentials, first.userName()).isEmpty());
        facade.updateAssignedTrainers(credentials, first.userName(), List.of(coach.userName()));
        facade.updateAssignedTrainers(credentials, second.userName(), List.of(spare.userName(), coach.userName()));

        var group = facade.createTraining(credentials, new CreateTrainingRequest(
            List.of(first.userId(), second.userId()), coach.userId(), "Group",
            TrainingType.YOGA, new Date(2000), 900000L
        ));
        var solo = facade.createTraining(credentials, new CreateTrainingRequest(
            List.of(first.userId()), coach.userId(), "Solo",
            TrainingType.YOGA, new Date(3000), 900000L
        ));
        var before = facade.createTraining(credentials, new CreateTrainingRequest(
            List.of(second.userId()), coach.userId(), "Before",
            TrainingType.YOGA, new Date(1000), 900000L
        ));

        var traineeResults = facade.findTraineeTrainings(credentials, new TraineeTrainingFilter(
            first.userName(), new Date(2000), new Date(3000), "ORR", TrainingType.YOGA
        ));
        assertEquals(java.util.Set.of(group.trainingId(), solo.trainingId()),
            traineeResults.stream().map(result -> result.trainingId()).collect(java.util.stream.Collectors.toSet()));
        assertTrue(facade.findTraineeTrainings(credentials, new TraineeTrainingFilter(
            first.userName(), null, null, null, TrainingType.WEIGHTS
        )).isEmpty());
        assertEquals(List.of(group.trainingId()), facade.findTrainerTrainings(credentials, new TrainerTrainingFilter(
            coach.userName(), new Date(2000), new Date(2000), "TON"
        )).stream().map(result -> result.trainingId()).toList());
        assertEquals(1, facade.findTrainerTrainings(credentials, new TrainerTrainingFilter(
            coach.userName(), new Date(2000), new Date(2000), "e"
        )).size());
        assertEquals(3, facade.findTrainerTrainings(credentials, new TrainerTrainingFilter(
            coach.userName(), null, null, null
        )).size());
        assertEquals(1, facade.findTraineeTrainings(credentials, new TraineeTrainingFilter(
            first.userName(), null, new Date(2000), null, null
        )).size());
        assertThrows(IllegalArgumentException.class, () -> facade.findTrainerTrainings(credentials,
            new TrainerTrainingFilter(coach.userName(), new Date(3000), new Date(2000), null)));
        assertThrows(IllegalArgumentException.class, () -> facade.findTraineeTrainings(credentials,
            new TraineeTrainingFilter(first.userName(), new Date(3000), new Date(2000), null, null)));
        assertThrows(EntityNotFoundException.class, () -> facade.findTraineeTrainings(credentials,
            new TraineeTrainingFilter("missing.user", null, null, null, null)));

        var invalid = new Credentials(auth.userName(), auth.password() + "incorrect");
        assertThrows(InvalidCredentialsExcepcion.class, () -> facade.updateAssignedTrainers(
            invalid, second.userName(), List.of()));
        assertThrows(InvalidCredentialsExcepcion.class, () -> facade.getAssignedTrainers(invalid, second.userName()));
        assertThrows(InvalidCredentialsExcepcion.class, () -> facade.getUnassignedTrainers(invalid, second.userName()));
        assertThrows(InvalidCredentialsExcepcion.class, () -> facade.deleteTraineeByUsername(invalid, first.userName()));
        assertThrows(InvalidCredentialsExcepcion.class, () -> facade.findTraineeTrainings(invalid,
            new TraineeTrainingFilter(first.userName(), null, null, null, null)));
        assertThrows(InvalidCredentialsExcepcion.class, () -> facade.findTrainerTrainings(invalid,
            new TrainerTrainingFilter(coach.userName(), null, null, null)));
        assertEquals(2, facade.getTraining(credentials, group.trainingId()).traineeIds().size());

        facade.deleteTraineeByUsername(credentials, first.userName());
        assertThrows(EntityNotFoundException.class, () -> facade.getTraineeByUsername(credentials, first.userName()));
        assertThrows(EntityNotFoundException.class, () -> facade.getTraining(credentials, solo.trainingId()));
        assertThrows(EntityNotFoundException.class, () -> facade.getTraining(credentials, group.trainingId()));
        assertEquals(second.userId(), facade.getTraineeByUsername(credentials, second.userName()).userId());
        assertEquals(List.of(second.userId()), facade.getTraining(credentials, before.trainingId()).traineeIds());
        assertEquals(java.util.Set.of(spare.userId(), coach.userId()), facade.getAssignedTrainers(credentials, second.userName())
            .stream().map(result -> result.userId()).collect(java.util.stream.Collectors.toSet()));
        facade.deleteTrainer(credentials, spare.userId());
        assertEquals(List.of(coach.userId()), facade.getAssignedTrainers(credentials, second.userName())
            .stream().map(result -> result.userId()).toList());
        assertThrows(EntityNotFoundException.class, () -> facade.deleteTraineeByUsername(credentials, "missing.user"));
    }

    private static void assertFacadeRejectsInvalidCredentials(GymFacade facade, Credentials valid, Integer id) {
        assertTrue(AopUtils.isAopProxy(facade));
        assertFalse(valid.toString().contains(valid.password()));
        assertEquals(id, facade.getTrainee(valid, id).userId());
        assertThrows(IllegalArgumentException.class, () -> facade.getAllTrainees(null));
        assertThrows(IllegalArgumentException.class, () -> facade.getAllTrainees(new Credentials(null, "password")));
        assertThrows(IllegalArgumentException.class, () -> facade.getAllTrainees(new Credentials(valid.username(), null)));
        assertThrows(InvalidCredentialsExcepcion.class,
            () -> facade.getAllTrainees(new Credentials("missing.user", "wrong")));

        var invalid = new Credentials(valid.username(), valid.password() + "incorrect");
        List<Runnable> protectedCalls = List.of(
            () -> facade.getTrainee(invalid, id),
            () -> facade.getTraineeByUsername(invalid, valid.username()),
            () -> facade.getAllTrainees(invalid),
            () -> facade.updateTrainee(invalid, null),
            () -> facade.activateTrainee(invalid, id),
            () -> facade.deactivateTrainee(invalid, id),
            () -> facade.deleteTrainee(invalid, id),
            () -> facade.getTrainer(invalid, id),
            () -> facade.getTrainerByUsername(invalid, valid.username()),
            () -> facade.getAllTrainers(invalid),
            () -> facade.updateTrainer(invalid, null),
            () -> facade.activateTrainer(invalid, id),
            () -> facade.deactivateTrainer(invalid, id),
            () -> facade.deleteTrainer(invalid, id),
            () -> facade.createTraining(invalid, null),
            () -> facade.getTraining(invalid, id),
            () -> facade.getAllTrainings(invalid),
            () -> facade.updateTraining(invalid, null),
            () -> facade.deleteTraining(invalid, id)
        );
        protectedCalls.forEach(call -> assertThrows(InvalidCredentialsExcepcion.class, call::run));
        assertEquals(id, facade.getTrainee(valid, id).userId());
        assertTrue(facade.getTrainee(valid, id).isActive());
    }

    @Test
    void daosUseTheirConfiguredBackingMaps() {
        try (var context = inMemoryContext()) {
            var trainee = new Trainee();
            context.getBean(TraineeDao.class).save(trainee);

            var trainer = new Trainer();
            context.getBean(TrainerDao.class).save(trainer);

            var training = new Training();
            context.getBean(TrainingDao.class).save(training);

            assertEquals(3, trainee.getUserId());
            assertEquals(4, trainer.getUserId());
            assertSame(trainee, context.getBean("traineeData", Map.class).get(trainee.getUserId()));
            assertSame(trainer, context.getBean("trainerData", Map.class).get(trainer.getUserId()));
            assertSame(training, context.getBean("trainingData", Map.class).get(training.getTrainingId()));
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
