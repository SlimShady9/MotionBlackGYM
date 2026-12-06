package com.epam.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Date;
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
import com.epam.domain.exeception.InvalidCredentialsExcepcion;
import com.epam.dto.request.ChangePasswordRequest;
import com.epam.dto.request.CreateTraineeRequest;
import com.epam.dto.request.CreateTrainerRequest;
import com.epam.dto.request.CreateTrainingRequest;
import com.epam.dto.request.UpdateTraineeRequest;
import com.epam.dto.request.UpdateTrainerRequest;
import com.epam.dto.request.UpdateTrainingRequest;
import com.epam.facade.GymFacade;
import com.epam.service.util.PasswordHasher;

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
        var passwordHasher = context.getBean(PasswordHasher.class);

        assertEquals("John.Smith", trainee.userName());
        assertEquals("john.smith1", trainer.userName());
        assertNotEquals(trainee.userId(), trainer.userId());
        assertEquals(10, trainee.password().length());
        assertEquals(10, trainer.password().length());
        assertTrue(passwordHasher.matches(trainee.password(), savedTrainee.getPassword()));
        assertTrue(passwordHasher.matches(trainer.password(), savedTrainer.getPassword()));
        assertTrue(trainees.getTrainee(trainee.userId()).isActive());
        assertTrue(trainers.getTrainer(trainer.userId()).isActive());
        assertFalse(trainee.toString().contains(trainee.password()));
    }

    @Test
    void findsProfilesByUsernameAndRejectsMissingOrInvalidUsernames() {
        var trainee = trainees.createTrainee(new CreateTraineeRequest("Sam", "Jones", null, "Gym"));
        var trainer = trainers.createTrainer(new CreateTrainerRequest("Alex", "Jones", TrainingType.YOGA));

        assertEquals(trainee.userId(), trainees.getTraineeByUsername(trainee.userName()).userId());
        assertEquals(trainer.userId(), trainers.getTrainerByUsername(trainer.userName()).userId());
        assertThrows(EntityNotFoundException.class, () -> trainees.getTraineeByUsername(trainer.userName()));
        assertThrows(EntityNotFoundException.class, () -> trainers.getTrainerByUsername(trainee.userName()));
        assertThrows(IllegalArgumentException.class, () -> trainees.getTraineeByUsername(null));
        assertThrows(IllegalArgumentException.class, () -> trainers.getTrainerByUsername(" "));
    }

    @Test
    void acceptsValidCredentialsForTraineesAndTrainers() {
        var authentication = context.getBean(AuthenticationService.class);
        var trainee = trainees.createTrainee(new CreateTraineeRequest("Sam", "Jones", null, "Gym"));
        var trainer = trainers.createTrainer(new CreateTrainerRequest("Alex", "Jones", TrainingType.YOGA));

        assertDoesNotThrow(() -> authentication.validateCredentials(trainee.userName(), trainee.password()));
        assertDoesNotThrow(() -> authentication.validateCredentials(trainer.userName(), trainer.password()));
    }

    @Test
    void rejectsIncorrectPasswordsAndUnknownUsersWithTheSameException() {
        var authentication = context.getBean(AuthenticationService.class);
        var trainee = trainees.createTrainee(new CreateTraineeRequest("Sam", "Jones", null, "Gym"));
        var trainer = trainers.createTrainer(new CreateTrainerRequest("Alex", "Jones", TrainingType.YOGA));

        assertThrows(InvalidCredentialsExcepcion.class,
            () -> authentication.validateCredentials(trainee.userName(), trainee.password() + "incorrect"));
        assertThrows(InvalidCredentialsExcepcion.class,
            () -> authentication.validateCredentials(trainer.userName(), trainer.password() + "incorrect"));
        assertThrows(InvalidCredentialsExcepcion.class,
            () -> authentication.validateCredentials("missing.user", "incorrect"));
    }

    @Test
    void rejectsInactiveUsersAndAllowsThemAfterReactivation() {
        var authentication = context.getBean(AuthenticationService.class);
        var trainee = trainees.createTrainee(new CreateTraineeRequest("Sam", "Jones", null, "Gym"));
        var trainer = trainers.createTrainer(new CreateTrainerRequest("Alex", "Jones", TrainingType.YOGA));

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
    void changesPasswordsForBothProfilesThroughFacade() {
        var authentication = context.getBean(AuthenticationService.class);
        var facade = context.getBean(GymFacade.class);
        var trainee = trainees.createTrainee(new CreateTraineeRequest("Sam", "Jones", null, "Gym"));
        var trainer = trainers.createTrainer(new CreateTrainerRequest("Alex", "Jones", TrainingType.YOGA));
        var passwordHasher = context.getBean(PasswordHasher.class);

        facade.changePassword(new ChangePasswordRequest(trainee.userName(), trainee.password(), "new-trainee-password"));
        facade.changePassword(new ChangePasswordRequest(trainer.userName(), trainer.password(), "new-trainer-password"));

        assertThrows(InvalidCredentialsExcepcion.class,
            () -> authentication.validateCredentials(trainee.userName(), trainee.password()));
        assertThrows(InvalidCredentialsExcepcion.class,
            () -> authentication.validateCredentials(trainer.userName(), trainer.password()));
        assertDoesNotThrow(() -> authentication.validateCredentials(trainee.userName(), "new-trainee-password"));
        assertDoesNotThrow(() -> authentication.validateCredentials(trainer.userName(), "new-trainer-password"));
        assertTrue(passwordHasher.matches("new-trainee-password",
            context.getBean(TraineeDao.class).get(trainee.userId()).orElseThrow().getPassword()));
        assertTrue(passwordHasher.matches("new-trainer-password",
            context.getBean(TrainerDao.class).get(trainer.userId()).orElseThrow().getPassword()));
    }

    @Test
    void rejectsPasswordChangesWithoutModifyingExistingCredentials() {
        var authentication = context.getBean(AuthenticationService.class);
        var trainee = trainees.createTrainee(new CreateTraineeRequest("Sam", "Jones", null, "Gym"));
        var trainer = trainers.createTrainer(new CreateTrainerRequest("Alex", "Jones", TrainingType.YOGA));

        assertThrows(NullPointerException.class, () -> authentication.changePassword(null));
        assertThrows(IllegalArgumentException.class,
            () -> authentication.changePassword(new ChangePasswordRequest(null, trainee.password(), "new")));
        assertThrows(IllegalArgumentException.class,
            () -> authentication.changePassword(new ChangePasswordRequest(trainee.userName(), " ", "new")));
        assertThrows(IllegalArgumentException.class,
            () -> authentication.changePassword(new ChangePasswordRequest(trainer.userName(), trainer.password(), null)));
        assertThrows(IllegalArgumentException.class,
            () -> authentication.changePassword(new ChangePasswordRequest(trainer.userName(), trainer.password(), "  ")));
        assertThrows(InvalidCredentialsExcepcion.class,
            () -> authentication.changePassword(new ChangePasswordRequest(trainee.userName(), "wrong", "new")));
        assertThrows(InvalidCredentialsExcepcion.class,
            () -> authentication.changePassword(new ChangePasswordRequest(trainer.userName(), "wrong", "new")));
        assertThrows(InvalidCredentialsExcepcion.class,
            () -> authentication.changePassword(new ChangePasswordRequest("missing.user", "wrong", "new")));

        trainees.deactivateTrainee(trainee.userId());
        trainers.deactivateTrainer(trainer.userId());
        assertThrows(IllegalStateException.class,
            () -> authentication.changePassword(new ChangePasswordRequest(trainee.userName(), trainee.password(), "new")));
        assertThrows(IllegalStateException.class,
            () -> authentication.changePassword(new ChangePasswordRequest(trainer.userName(), trainer.password(), "new")));
        trainees.activateTrainee(trainee.userId());
        trainers.activateTrainer(trainer.userId());
        assertDoesNotThrow(() -> authentication.validateCredentials(trainee.userName(), trainee.password()));
        assertDoesNotThrow(() -> authentication.validateCredentials(trainer.userName(), trainer.password()));
    }

    @Test
    void passwordChangeRequestDoesNotExposePasswordsInToString() {
        var request = new ChangePasswordRequest("user", "old-secret", "new-secret");

        assertFalse(request.toString().contains("old-secret"));
        assertFalse(request.toString().contains("new-secret"));
    }

    @Test
    void changesTrainerStatusAndRejectsRepeatedTransitions() {
        var trainer = trainers.createTrainer(new CreateTrainerRequest("Alex", "Jones", TrainingType.YOGA));
        var id = trainer.userId();

        assertThrows(IllegalStateException.class, () -> trainers.activateTrainer(id));
        assertTrue(trainers.getTrainer(id).isActive());
        trainers.deactivateTrainer(id);
        assertFalse(trainers.getTrainer(id).isActive());
        assertThrows(IllegalStateException.class, () -> trainers.deactivateTrainer(id));
        assertFalse(trainers.getTrainer(id).isActive());
        trainers.activateTrainer(id);
        assertTrue(trainers.getTrainer(id).isActive());
        assertThrows(IllegalArgumentException.class, () -> trainers.activateTrainer(null));
        assertThrows(IllegalArgumentException.class, () -> trainers.deactivateTrainer(null));
        assertThrows(EntityNotFoundException.class, () -> trainers.deactivateTrainer(-1));
    }

    @Test
    void changesTraineeStatusAndRejectsRepeatedTransitions() {
        var trainee = trainees.createTrainee(new CreateTraineeRequest("Sam", "Jones", null, "Gym"));
        var id = trainee.userId();

        assertThrows(IllegalStateException.class, () -> trainees.activateTrainee(id));
        assertTrue(trainees.getTrainee(id).isActive());
        trainees.deactivateTrainee(id);
        assertFalse(trainees.getTrainee(id).isActive());
        assertThrows(IllegalStateException.class, () -> trainees.deactivateTrainee(id));
        assertFalse(trainees.getTrainee(id).isActive());
        trainees.activateTrainee(id);
        assertTrue(trainees.getTrainee(id).isActive());
        assertThrows(IllegalArgumentException.class, () -> trainees.activateTrainee(null));
        assertThrows(IllegalArgumentException.class, () -> trainees.deactivateTrainee(null));
        assertThrows(EntityNotFoundException.class, () -> trainees.deactivateTrainee(-1));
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
        assertEquals(trainer.userName(), renamed.userName());
        assertEquals(TrainingType.WEIGHTS, trainers.getTrainer(trainer.userId()).specialization());
        assertEquals(2, trainees.getAllTrainees().size());
        assertEquals(2, trainers.getAllTrainers().size());
    }

    @Test
    void validatesNewTraineeValuesRatherThanStoredValues() {
        var stored = context.getBean(TraineeDao.class).get(0).orElseThrow();
        stored.setFirstName("");

        var updated = trainees.updateTrainee(new UpdateTraineeRequest(
            0, "Restored", "Morgan", null, "Gym"
        ));
        assertEquals("Restored", updated.firstName());
        assertThrows(IllegalArgumentException.class, () -> trainees.updateTrainee(
            new UpdateTraineeRequest(0, " ", "Morgan", null, "Changed")
        ));
        assertEquals("Restored", trainees.getTrainee(0).firstName());
        assertEquals("Gym", trainees.getTrainee(0).address());
    }

    @Test
    void rejectsInvalidTrainerNamesWithoutChangingProfile() {
        var trainer = trainers.createTrainer(new CreateTrainerRequest("Jane", "Smith", TrainingType.YOGA));
        assertThrows(IllegalArgumentException.class, () -> trainers.createTrainer(
            new CreateTrainerRequest(null, "Smith", TrainingType.YOGA)
        ));
        assertThrows(IllegalArgumentException.class, () -> trainers.updateTrainer(
            new UpdateTrainerRequest(trainer.userId(), "Jane", " ", TrainingType.WEIGHTS)
        ));
        var stored = trainers.getTrainer(trainer.userId());
        assertEquals("Smith", stored.lastName());
        assertEquals(TrainingType.YOGA, stored.specialization());
    }

    @Test
    void rejectsInvalidTraineeNamesOnCreateAndUpdate() {
        var trainee = trainees.createTrainee(new CreateTraineeRequest("Sam", "Jones", null, "Gym"));
        for (var names : Arrays.asList(
            Arrays.asList(null, "Jones"),
            Arrays.asList(" ", "Jones"),
            Arrays.asList("Sam", null),
            Arrays.asList("Sam", "\t")
        )) {
            assertThrows(IllegalArgumentException.class, () -> trainees.createTrainee(
                new CreateTraineeRequest(names.get(0), names.get(1), null, "Gym")
            ));
            assertThrows(IllegalArgumentException.class, () -> trainees.updateTrainee(
                new UpdateTraineeRequest(trainee.userId(), names.get(0), names.get(1), null, "Changed")
            ));
        }
        var stored = trainees.getTrainee(trainee.userId());
        assertEquals("Sam", stored.firstName());
        assertEquals("Jones", stored.lastName());
        assertEquals("Gym", stored.address());
        assertEquals(2, trainees.getAllTrainees().size());
    }

    @Test
    void rejectsMissingTrainerSpecializationOnCreateAndUpdate() {
        var trainer = trainers.createTrainer(new CreateTrainerRequest("Jane", "Smith", TrainingType.YOGA));
        assertThrows(IllegalArgumentException.class, () -> trainers.createTrainer(
            new CreateTrainerRequest("John", "Smith", null)
        ));
        assertThrows(IllegalArgumentException.class, () -> trainers.updateTrainer(
            new UpdateTrainerRequest(trainer.userId(), "Changed", "Smith", null)
        ));
        var stored = trainers.getTrainer(trainer.userId());
        assertEquals("Jane", stored.firstName());
        assertEquals(TrainingType.YOGA, stored.specialization());
        assertEquals(2, trainers.getAllTrainers().size());
    }

    @Test
    void acceptsOptionalAndNonFutureBirthDatesAndRejectsFutureOnes() {
        var zone = ZoneId.systemDefault();
        var today = LocalDate.now(zone);
        var past = Date.from(today.minusDays(1).atStartOfDay(zone).toInstant());
        var sameDay = Date.from(today.atTime(23, 59).atZone(zone).toInstant());
        var future = Date.from(today.plusDays(1).atStartOfDay(zone).toInstant());

        var trainee = trainees.createTrainee(new CreateTraineeRequest("Sam", "Jones", past, null));
        trainees.updateTrainee(new UpdateTraineeRequest(trainee.userId(), "Sam", "Jones", sameDay, null));
        assertEquals(sameDay, trainees.getTrainee(trainee.userId()).dateOfBirth());
        trainees.updateTrainee(new UpdateTraineeRequest(trainee.userId(), "Sam", "Jones", null, null));
        assertNull(trainees.getTrainee(trainee.userId()).dateOfBirth());

        assertThrows(IllegalArgumentException.class, () -> trainees.createTrainee(
            new CreateTraineeRequest("Future", "Person", future, null)
        ));
        assertThrows(IllegalArgumentException.class, () -> trainees.updateTrainee(
            new UpdateTraineeRequest(trainee.userId(), "Changed", "Jones", future, null)
        ));
        assertEquals("Sam", trainees.getTrainee(trainee.userId()).firstName());
        assertNull(trainees.getTrainee(trainee.userId()).dateOfBirth());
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
            new CreateTrainingRequest(List.of(0), 2, "Yoga", TrainingType.YOGA, new Date(0), 900000L)
        );
        assertNotNull(created.trainingId());
        assertEquals(List.of(0), created.traineeIds());
        assertEquals(2, created.trainerId());
        assertEquals(2, trainings.getAllTrainings().size());

        assertThrows(EntityNotFoundException.class, () -> trainings.updateTraining(
            new UpdateTrainingRequest(created.trainingId(), List.of(0, 999), 2, "Changed", TrainingType.WEIGHTS, new Date(0), 1800000L)
        ));
        assertEquals("Yoga", trainings.getTraining(created.trainingId()).trainingName());
        assertEquals(List.of(0), trainings.getTraining(created.trainingId()).traineeIds());

        var updated = trainings.updateTraining(
            new UpdateTrainingRequest(created.trainingId(), List.of(0), 2, "Changed", TrainingType.WEIGHTS, new Date(0), 1800000L)
        );
        assertEquals("Changed", updated.trainingName());
        trainings.deleteTraining(created.trainingId());
        assertThrows(EntityNotFoundException.class, () -> trainings.getTraining(created.trainingId()));
        assertThrows(EntityNotFoundException.class, () -> trainings.createTraining(
            new CreateTrainingRequest(List.of(0), 999, "Missing trainer", TrainingType.YOGA, new Date(0), 900000L)
        ));
    }

    @Test
    void managesMultipleTraineesAndProtectsEachFromDeletion() {
        var second = trainees.createTrainee(new CreateTraineeRequest("Sam", "Jones", null, "Gym"));
        var created = trainings.createTraining(
            new CreateTrainingRequest(List.of(0, second.userId()), 2, "Group", TrainingType.YOGA, new Date(0), 900000L)
        );
        assertEquals(List.of(0, second.userId()), created.traineeIds());
        assertThrows(IllegalStateException.class, () -> trainees.deleteTrainee(second.userId()));

        var updated = trainings.updateTraining(
            new UpdateTrainingRequest(created.trainingId(), List.of(second.userId()), 2, "Group", TrainingType.YOGA, new Date(0), 900000L)
        );
        assertEquals(List.of(second.userId()), updated.traineeIds());
        assertEquals(List.of(second.userId()), trainings.getTraining(created.trainingId()).traineeIds());
        assertThrows(IllegalStateException.class, () -> trainees.deleteTrainee(second.userId()));
        trainings.deleteTraining(created.trainingId());
        trainees.deleteTrainee(second.userId());
        assertThrows(IllegalStateException.class, () -> trainees.deleteTrainee(0));
    }

    @Test
    void rejectsInvalidParticipantsWithoutChangingTraining() {
        var original = trainings.createTraining(
            new CreateTrainingRequest(List.of(0), 2, "Original", TrainingType.YOGA, new Date(0), 900000L)
        );
        for (var ids : Arrays.asList(null, List.<Integer>of(), List.of(0, 0), Arrays.asList(0, null))) {
            assertThrows(IllegalArgumentException.class, () -> trainings.createTraining(
                new CreateTrainingRequest(ids, 2, "Invalid", TrainingType.YOGA, new Date(0), 900000L)
            ));
            assertThrows(IllegalArgumentException.class, () -> trainings.updateTraining(
                new UpdateTrainingRequest(original.trainingId(), ids, 2, "Invalid", TrainingType.YOGA, new Date(0), 900000L)
            ));
        }
        assertEquals("Original", trainings.getTraining(original.trainingId()).trainingName());
        assertEquals(List.of(0), trainings.getTraining(original.trainingId()).traineeIds());
        assertThrows(EntityNotFoundException.class, () -> trainings.createTraining(
            new CreateTrainingRequest(List.of(0, 999), 2, "Missing", TrainingType.YOGA, new Date(0), 900000L)
        ));
        assertEquals(2, trainings.getAllTrainings().size());
    }

    @Test
    void rejectsMissingTrainingDetailsBeforeCreatingOrUpdating() {
        var date = new Date(0);
        var original = trainings.createTraining(
            new CreateTrainingRequest(List.of(0), 2, "Original", TrainingType.YOGA, date, 900000L)
        );
        for (var invalid : List.of(
            new CreateTrainingRequest(List.of(0), 2, null, TrainingType.YOGA, date, 900000L),
            new CreateTrainingRequest(List.of(0), 2, " ", TrainingType.YOGA, date, 900000L),
            new CreateTrainingRequest(List.of(0), 2, "Changed", TrainingType.YOGA, null, 900000L),
            new CreateTrainingRequest(List.of(0), 2, "Changed", TrainingType.YOGA, date, null)
        )) {
            assertThrows(IllegalArgumentException.class, () -> trainings.createTraining(invalid));
            assertThrows(IllegalArgumentException.class, () -> trainings.updateTraining(
                new UpdateTrainingRequest(
                    original.trainingId(), invalid.traineeIds(), invalid.trainerId(), invalid.trainingName(),
                    invalid.trainingType(), invalid.date(), invalid.trainingDuration()
                )
            ));
        }
        assertEquals(2, trainings.getAllTrainings().size());
        var unchanged = trainings.getTraining(original.trainingId());
        assertEquals("Original", unchanged.trainingName());
        assertEquals(date, unchanged.date());
        assertEquals(900000L, unchanged.trainingDuration());
    }

    @Test
    void rejectsMissingTrainingTypeOnCreateAndUpdate() {
        var date = new Date(0);
        var original = trainings.createTraining(
            new CreateTrainingRequest(List.of(0), 2, "Original", TrainingType.YOGA, date, 900000L)
        );
        assertThrows(IllegalArgumentException.class, () -> trainings.createTraining(
            new CreateTrainingRequest(List.of(0), 2, "Invalid", null, date, 900000L)
        ));
        assertThrows(IllegalArgumentException.class, () -> trainings.updateTraining(
            new UpdateTrainingRequest(original.trainingId(), List.of(0), 2, "Changed", null, date, 900000L)
        ));
        assertEquals(2, trainings.getAllTrainings().size());
        assertEquals("Original", trainings.getTraining(original.trainingId()).trainingName());
        assertEquals(TrainingType.YOGA, trainings.getTraining(original.trainingId()).trainingType());
    }

    @Test
    void requiresNonNegativeFifteenMinuteIntervals() {
        var date = new Date(0);
        var created = trainings.createTraining(
            new CreateTrainingRequest(List.of(0), 2, "Original", TrainingType.YOGA, date, 0L)
        );
        assertEquals(0L, created.trainingDuration());
        var updated = trainings.updateTraining(
            new UpdateTrainingRequest(created.trainingId(), List.of(0), 2, "Original", TrainingType.YOGA, date, 1800000L)
        );
        assertEquals(1800000L, updated.trainingDuration());

        for (long invalid : new long[] {-900000L, 1L, 899999L, 900001L}) {
            assertThrows(IllegalArgumentException.class, () -> trainings.createTraining(
                new CreateTrainingRequest(List.of(0), 2, "Invalid", TrainingType.YOGA, date, invalid)
            ));
            assertThrows(IllegalArgumentException.class, () -> trainings.updateTraining(
                new UpdateTrainingRequest(created.trainingId(), List.of(0), 2, "Invalid", TrainingType.YOGA, date, invalid)
            ));
        }
        assertEquals(2, trainings.getAllTrainings().size());
        assertEquals(1800000L, trainings.getTraining(created.trainingId()).trainingDuration());
        assertEquals("Original", trainings.getTraining(created.trainingId()).trainingName());
    }

    @Test
    void rejectsMissingUserAndTrainingIdsAtServiceBoundary() {
        assertThrows(IllegalArgumentException.class, () -> trainees.updateTrainee(
            new UpdateTraineeRequest(null, "Sam", "Jones", null, null)
        ));
        assertThrows(IllegalArgumentException.class, () -> trainers.updateTrainer(
            new UpdateTrainerRequest(null, "Sam", "Jones", TrainingType.YOGA)
        ));
        assertThrows(IllegalArgumentException.class, () -> trainings.updateTraining(
            new UpdateTrainingRequest(null, List.of(0), 2, "Yoga", TrainingType.YOGA, new Date(0), 900000L)
        ));
        assertThrows(IllegalArgumentException.class, () -> trainings.createTraining(
            new CreateTrainingRequest(List.of(0), null, "Yoga", TrainingType.YOGA, new Date(0), 900000L)
        ));
        assertThrows(IllegalArgumentException.class, () -> trainings.updateTraining(
            new UpdateTrainingRequest(1, List.of(0), null, "Yoga", TrainingType.YOGA, new Date(0), 900000L)
        ));
        assertThrows(IllegalArgumentException.class, () -> trainees.getTrainee(null));
        assertThrows(IllegalArgumentException.class, () -> trainees.deleteTrainee(null));
        assertThrows(IllegalArgumentException.class, () -> trainers.getTrainer(null));
        assertThrows(IllegalArgumentException.class, () -> trainers.deleteTrainer(null));
        assertThrows(IllegalArgumentException.class, () -> trainings.getTraining(null));
        assertThrows(IllegalArgumentException.class, () -> trainings.deleteTraining(null));
    }
}
