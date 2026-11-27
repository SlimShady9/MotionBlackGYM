package com.epam.dto.request;

import java.util.Date;

import com.epam.domain.Trainee;
import com.epam.domain.Trainer;
import com.epam.domain.Training;
import com.epam.domain.TrainingType;

public record CreateTrainingRequest(
    Integer trainingId,
    Integer traineeId,
    Integer trainerId,
    String trainingName,
    TrainingType trainingType,
    Date date,
    Long trainingDuration
) {
    public Training toEntity(Trainee trainee, Trainer trainer) {
        var training = new Training();
        training.setTrainingId(trainingId);
        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setTrainingName(trainingName);
        training.setTrainingType(trainingType);
        training.setDate(date);
        training.setTrainingDuration(trainingDuration);
        return training;
    }
}
