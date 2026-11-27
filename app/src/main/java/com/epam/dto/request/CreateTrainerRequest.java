package com.epam.dto.request;

import java.util.Date;

import com.epam.domain.Trainer;

public record CreateTrainerRequest(
    String firstName,
    String lastName,
    Date dateOfBirth,
    String address
) {
    public Trainer toEntity() {
        var trainer = new Trainer();
        trainer.setFirstName(firstName);
        trainer.setLastName(lastName);
        trainer.setDateOfBirth(dateOfBirth);
        trainer.setAddress(address);
        return trainer;
    }
}
