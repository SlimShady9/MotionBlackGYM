package com.epam.service.util.validator;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

import com.epam.domain.TrainingType;

public final class TrainingValidator {

    private static final long FIFTEEN_MINUTES_MILLIS = 15 * 60 * 1000L;

    private TrainingValidator() {}

    public static void validateTrainingType(TrainingType trainingType) {
        if (trainingType == null) {
            throw new IllegalArgumentException("Training type must not be null");
        }
    }

    public static void validateTrainingId(Integer trainingId) {
        if (trainingId == null) {
            throw new IllegalArgumentException("Training ID must not be null");
        }
    }

    public static void validateTrainerId(Integer trainerId) {
        if (trainerId == null) {
            throw new IllegalArgumentException("Trainer ID must not be null");
        }
    }

    public static void validateTraineeIds(List<Integer> ids) {
        if (ids == null || ids.isEmpty() || ids.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Training must have at least one valid trainee ID");
        }
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new IllegalArgumentException("Training trainee IDs must be unique");
        }
    }

    public static void validateTraining(
        String trainingName,
        Date trainingDate,
        Long trainingDuration
    ) {
        if (trainingName == null || trainingName.isBlank()) {
            throw new IllegalArgumentException("Training name must not be blank");
        }
        if (trainingDate == null) {
            throw new IllegalArgumentException("Training date must not be null");
        }
        if (trainingDuration == null) {
            throw new IllegalArgumentException("Training duration must not be null");
        }
        if (trainingDuration < 0 ) {
            throw new IllegalArgumentException("Training duration must be non-negative and a multiple of 15 minutes");
        }
        if (trainingDuration % FIFTEEN_MINUTES_MILLIS != 0) {
            throw new IllegalArgumentException("Training duration must be a multiple of 15 minutes");
        }
    }
}
