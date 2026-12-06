package com.epam.dto.response;

import com.epam.domain.Trainer;
import com.epam.domain.TrainingType;

public record TrainerResponse(
    Integer userId,
    String firstName,
    String lastName,
    String userName,
    Boolean isActive,
    TrainingType specialization
) {
    public static TrainerResponse fromEntity(Trainer trainer) {
        return new TrainerResponse(
            trainer.getUserId(), trainer.getFirstName(), trainer.getLastName(),
            trainer.getUserName(), trainer.getIsActive(), trainer.getSpecialization()
        );
    }
}
