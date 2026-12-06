package com.epam.service.util.validator;

import com.epam.domain.TrainingType;

public final class TrainerValidator {

    private TrainerValidator() {}

    public static void validateSpecialization(TrainingType specialization) {
        if (specialization == null) {
            throw new IllegalArgumentException("Trainer specialization must not be null");
        }
    }
}
