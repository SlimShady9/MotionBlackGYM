package com.epam.dto.response;

import java.util.Date;

import com.epam.domain.Training;
import com.epam.domain.TrainingType;

public record TrainingResponse(
    Integer trainingId,
    Integer traineeId,
    Integer trainerId,
    String trainingName,
    TrainingType trainingType,
    Date date,
    Long trainingDuration
) {
    public static TrainingResponse fromEntity(Training training) {
        return new TrainingResponse(
            training.getTrainingId(), training.getTrainee().getUserId(), training.getTrainer().getUserId(),
            training.getTrainingName(), training.getTrainingType(), training.getDate(), training.getTrainingDuration()
        );
    }
}
