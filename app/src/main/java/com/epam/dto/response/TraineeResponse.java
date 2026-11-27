package com.epam.dto.response;

import com.epam.domain.Trainee;
import com.epam.domain.TrainingType;

public record TraineeResponse(
    Integer userId,
    String firstName,
    String lastName,
    String userName,
    Boolean isActive,
    TrainingType specialization
) {
    public static TraineeResponse fromEntity(Trainee trainee) {
        return new TraineeResponse(
            trainee.getUserId(), trainee.getFirstName(), trainee.getLastName(),
            trainee.getUserName(), trainee.getIsActive(), trainee.getSpecialization()
        );
    }
}
