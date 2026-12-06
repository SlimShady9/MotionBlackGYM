package com.epam.dao;

import java.util.List;
import java.util.Set;

import com.epam.domain.Trainee;
import com.epam.domain.Trainer;

public interface TraineeDao extends Dao<Trainee>, UserDao<Trainee> {
    Set<Integer> getAssignedTrainerIds(Integer traineeId);

    void replaceAssignedTrainers(Integer traineeId, List<Trainer> trainers);
}
