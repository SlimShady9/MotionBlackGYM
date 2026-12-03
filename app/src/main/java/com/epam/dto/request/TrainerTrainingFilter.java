package com.epam.dto.request;

import java.util.Date;

public record TrainerTrainingFilter(
    String trainerUsername,
    Date from,
    Date to,
    String traineeName
) {}
