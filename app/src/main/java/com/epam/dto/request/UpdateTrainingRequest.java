package com.epam.dto.request;

import java.util.Date;

import com.epam.domain.Trainee;
import com.epam.domain.Trainer;
import com.epam.domain.Training;
import com.epam.domain.TrainingType;

public record UpdateTrainingRequest(
    Integer trainingId,
    Integer traineeId,
    Integer trainerId,
    String trainingName,
    TrainingType trainingType,
    Date date,
    Long trainingDuration
) {
    public void applyTo(Training training, Trainee trainee, Trainer trainer) {
        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setTrainingName(trainingName);
        training.setTrainingType(trainingType);
        training.setDate(date);
        training.setTrainingDuration(trainingDuration);
    }
}
