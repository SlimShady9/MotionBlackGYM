package com.epam.dto.response;

import java.util.Date;
import java.util.List;

import com.epam.domain.Trainee;
import com.epam.domain.Training;
import com.epam.domain.TrainingType;

public record TrainingResponse(
    Integer trainingId,
    List<Integer> traineeIds,
    Integer trainerId,
    String trainingName,
    TrainingType trainingType,
    Date date,
    Long trainingDuration
) {
    public static TrainingResponse fromEntity(Training training) {
        return new TrainingResponse(
            training.getTrainingId(), training.getTrainees().stream().map(Trainee::getUserId).toList(),
            training.getTrainer().getUserId(),
            training.getTrainingName(), training.getTrainingType(), training.getDate(), training.getTrainingDuration()
        );
    }
}
