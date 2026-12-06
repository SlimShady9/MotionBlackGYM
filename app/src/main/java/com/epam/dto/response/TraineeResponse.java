package com.epam.dto.response;

import java.util.Date;

import com.epam.domain.Trainee;

public record TraineeResponse(
    Integer userId,
    String firstName,
    String lastName,
    String userName,
    Boolean isActive,
    Date dateOfBirth,
    String address
) {
    public static TraineeResponse fromEntity(Trainee trainee) {
        return new TraineeResponse(
            trainee.getUserId(), trainee.getFirstName(), trainee.getLastName(),
            trainee.getUserName(), trainee.getIsActive(), trainee.getDateOfBirth(), trainee.getAddress()
        );
    }
}
