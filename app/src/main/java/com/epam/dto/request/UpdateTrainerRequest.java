package com.epam.dto.request;

import com.epam.domain.Trainer;
import com.epam.domain.TrainingType;

public record UpdateTrainerRequest(
    Integer userId,
    String firstName,
    String lastName,
    TrainingType specialization
) {
    public void applyTo(Trainer trainer) {
        trainer.setFirstName(firstName);
        trainer.setLastName(lastName);
        trainer.setSpecialization(specialization);
    }
}
