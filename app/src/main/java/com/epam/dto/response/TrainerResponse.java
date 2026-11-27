package com.epam.dto.response;

import java.util.Date;

import com.epam.domain.Trainer;

public record TrainerResponse(
    Integer userId,
    String firstName,
    String lastName,
    String userName,
    Boolean isActive,
    Date dateOfBirth,
    String address
) {
    public static TrainerResponse fromEntity(Trainer trainer) {
        return new TrainerResponse(
            trainer.getUserId(), trainer.getFirstName(), trainer.getLastName(),
            trainer.getUserName(), trainer.getIsActive(), trainer.getDateOfBirth(), trainer.getAddress()
        );
    }
}
