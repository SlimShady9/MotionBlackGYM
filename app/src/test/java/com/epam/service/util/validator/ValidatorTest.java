package com.epam.service.util.validator;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.epam.domain.TrainingType;

class ValidatorTest {

    @Test
    void namesMustNotBeNullOrBlank() {
        assertDoesNotThrow(() -> UserValidator.validateNames("Alex", "Morgan"));
        for (String invalid : Arrays.asList(null, "", " \t")) {
            assertThrows(IllegalArgumentException.class, () -> UserValidator.validateNames(invalid, "Morgan"));
            assertThrows(IllegalArgumentException.class, () -> UserValidator.validateNames("Alex", invalid));
        }
    }

    @Test
    void authenticationFieldsMustNotBeNullOrBlank() {
        assertDoesNotThrow(() -> AuthenticationValidator.validateUsername("Alex.Morgan"));
        assertDoesNotThrow(() -> AuthenticationValidator.validatePassword("valid password"));
        for (String invalid : Arrays.asList(null, "", " \t")) {
            assertThrows(IllegalArgumentException.class, () -> AuthenticationValidator.validateUsername(invalid));
            assertThrows(IllegalArgumentException.class, () -> AuthenticationValidator.validatePassword(invalid));
        }
    }

    @Test
    void dateOfBirthMayBeAbsentOrTodayButNotInTheFuture() {
        var zone = ZoneId.systemDefault();
        var today = LocalDate.now(zone);
        var past = Date.from(today.minusYears(1).atStartOfDay(zone).toInstant());
        var sameDay = Date.from(today.atTime(23, 59).atZone(zone).toInstant());
        var future = Date.from(today.plusDays(1).atStartOfDay(zone).toInstant());

        assertDoesNotThrow(() -> TraineeValidator.validateDateOfBirth(null));
        assertDoesNotThrow(() -> TraineeValidator.validateDateOfBirth(past));
        assertDoesNotThrow(() -> TraineeValidator.validateDateOfBirth(sameDay));
        assertThrows(IllegalArgumentException.class, () -> TraineeValidator.validateDateOfBirth(future));
    }

    @Test
    void specializationAndTrainingTypeAreRequired() {
        assertDoesNotThrow(() -> TrainerValidator.validateSpecialization(TrainingType.YOGA));
        assertThrows(IllegalArgumentException.class, () -> TrainerValidator.validateSpecialization(null));
        assertDoesNotThrow(() -> TrainingValidator.validateTrainingType(TrainingType.YOGA));
        assertThrows(IllegalArgumentException.class, () -> TrainingValidator.validateTrainingType(null));
    }

    @Test
    void trainingRequiresDistinctNonNullTraineeIds() {
        assertDoesNotThrow(() -> TrainingValidator.validateTraineeIds(List.of(1, 2)));
        for (var invalid : Arrays.asList(null, List.<Integer>of(), Arrays.asList(1, null), List.of(1, 1))) {
            assertThrows(IllegalArgumentException.class, () -> TrainingValidator.validateTraineeIds(invalid));
        }
    }

    @Test
    void trainingRequiresNameDateAndDuration() {
        var date = new Date(0);
        assertThrows(IllegalArgumentException.class, () -> TrainingValidator.validateTraining(null, date, 900000L));
        assertThrows(IllegalArgumentException.class, () -> TrainingValidator.validateTraining(" ", date, 900000L));
        assertThrows(IllegalArgumentException.class, () -> TrainingValidator.validateTraining("Yoga", null, 900000L));
        assertThrows(IllegalArgumentException.class, () -> TrainingValidator.validateTraining("Yoga", date, null));
    }

    @Test
    void trainingDurationMustBeNonNegativeMultipleOfFifteenMinutes() {
        var date = new Date(0);
        for (long valid : new long[] {0L, 900000L, 1800000L}) {
            assertDoesNotThrow(() -> TrainingValidator.validateTraining("Yoga", date, valid));
        }
        for (long invalid : new long[] {-900000L, -1L, 1L, 899999L, 900001L}) {
            assertThrows(IllegalArgumentException.class,
                () -> TrainingValidator.validateTraining("Yoga", date, invalid));
        }
    }
}
