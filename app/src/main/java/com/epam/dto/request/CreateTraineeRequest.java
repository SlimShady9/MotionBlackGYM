package com.epam.dto.request;

import java.util.Date;

import com.epam.domain.Trainee;

public record CreateTraineeRequest(
    String firstName,
    String lastName,
    Date dateOfBirth,
    String address
) {
    public Trainee toEntity() {
        var trainee = new Trainee();
        trainee.setFirstName(firstName);
        trainee.setLastName(lastName);
        trainee.setDateOfBirth(dateOfBirth);
        trainee.setAddress(address);
        return trainee;
    }
}
