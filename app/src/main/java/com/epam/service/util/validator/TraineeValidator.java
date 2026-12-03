package com.epam.service.util.validator;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

public final class TraineeValidator {

    private TraineeValidator() {}

    public static void validateDateOfBirth(Date dateOfBirth) {
        var zone = ZoneId.systemDefault();
        if (dateOfBirth != null && Instant.ofEpochMilli(dateOfBirth.getTime()).atZone(zone).toLocalDate()
            .isAfter(LocalDate.now(zone))) {
            throw new IllegalArgumentException("Date of birth must not be in the future");
        }
    }
}
