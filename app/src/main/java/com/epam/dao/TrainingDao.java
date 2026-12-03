package com.epam.dao;

import java.util.Date;
import java.util.List;

import com.epam.domain.Training;
import com.epam.domain.TrainingType;

public interface TrainingDao extends Dao<Training> {
    List<Training> findForTrainee(Integer traineeId, Date from, Date to, String trainerName, TrainingType type);

    List<Training> findForTrainer(Integer trainerId, Date from, Date to, String traineeName);
}
