package com.epam.dto.request;

import com.epam.domain.Trainee;
import com.epam.domain.TrainingType;

public record CreateTraineeRequest(
    String firstName,
    String lastName,
    TrainingType specialization
) {
    public Trainee toEntity() {
        var trainee = new Trainee();
        trainee.setFirstName(firstName);
        trainee.setLastName(lastName);
        trainee.setSpecialization(specialization);
        return trainee;
    }
}
