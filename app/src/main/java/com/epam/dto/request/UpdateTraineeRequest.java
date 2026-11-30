package com.epam.dto.request;

import java.util.Date;

import com.epam.domain.Trainee;

public record UpdateTraineeRequest(
    Integer userId,
    String firstName,
    String lastName,
    Date dateOfBirth,
    String address
) {
    public void applyTo(Trainee trainee) {
        trainee.setFirstName(firstName);
        trainee.setLastName(lastName);
        trainee.setDateOfBirth(dateOfBirth);
        trainee.setAddress(address);
    }
}
