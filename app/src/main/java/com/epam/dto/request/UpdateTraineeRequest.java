package com.epam.dto.request;

import com.epam.domain.Trainee;
import com.epam.domain.TrainingType;

public record UpdateTraineeRequest(
    Integer userId,
    String firstName,
    String lastName,
    TrainingType specialization
) {
    public void applyTo(Trainee trainee) {
        trainee.setFirstName(firstName);
        trainee.setLastName(lastName);
        trainee.setSpecialization(specialization);
    }
}
