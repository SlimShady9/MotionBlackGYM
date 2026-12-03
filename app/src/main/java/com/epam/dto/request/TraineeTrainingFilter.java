package com.epam.dto.request;

import java.util.Date;

import com.epam.domain.TrainingType;

public record TraineeTrainingFilter(
    String traineeUsername,
    Date from,
    Date to,
    String trainerName,
    TrainingType trainingType
) {}
