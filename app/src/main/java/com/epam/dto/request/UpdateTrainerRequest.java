package com.epam.dto.request;

import java.util.Date;

import com.epam.domain.Trainer;

public record UpdateTrainerRequest(
    Integer userId,
    String firstName,
    String lastName,
    Date dateOfBirth,
    String address
) {
    public void applyTo(Trainer trainer) {
        trainer.setFirstName(firstName);
        trainer.setLastName(lastName);
        trainer.setDateOfBirth(dateOfBirth);
        trainer.setAddress(address);
    }
}
