package com.epam.dto.request;

import com.epam.domain.Trainer;
import com.epam.domain.TrainingType;

public record CreateTrainerRequest(
    String firstName,
    String lastName,
    TrainingType specialization
) {
    public Trainer toEntity() {
        var trainer = new Trainer();
        trainer.setFirstName(firstName);
        trainer.setLastName(lastName);
        trainer.setSpecialization(specialization);
        return trainer;
    }
}
