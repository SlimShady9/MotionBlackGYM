package com.epam.dao.impl.dba;

import com.epam.dao.entity.TraineeEntity;
import com.epam.dao.entity.TrainerEntity;
import com.epam.dao.entity.TrainingEntity;
import com.epam.dao.entity.TrainingTypeEntity;
import com.epam.dao.entity.UserEntity;
import com.epam.domain.Trainee;
import com.epam.domain.Trainer;
import com.epam.domain.Training;
import com.epam.domain.TrainingType;
import com.epam.domain.User;

final class EntityMapper {

    private EntityMapper() {}

    static void copyUser(User source, UserEntity target) {
        target.setFirstName(source.getFirstName());
        target.setLastName(source.getLastName());
        target.setUserName(source.getUserName());
        target.setPassword(source.getPassword());
        target.setIsActive(source.getIsActive());
    }

    private static void copyUser(UserEntity source, User target) {
        target.setUserId(source.getUserId());
        target.setFirstName(source.getFirstName());
        target.setLastName(source.getLastName());
        target.setUserName(source.getUserName());
        target.setPassword(source.getPassword());
        target.setIsActive(source.getIsActive());
    }

    static void copyTrainee(Trainee source, TraineeEntity target) {
        copyUser(source, target);
        target.setDateOfBirth(source.getDateOfBirth());
        target.setAddress(source.getAddress());
    }

    static Trainee toDomain(TraineeEntity source) {
        var target = new Trainee();
        copyUser(source, target);
        target.setDateOfBirth(source.getDateOfBirth());
        target.setAddress(source.getAddress());
        return target;
    }

    static Trainer toDomain(TrainerEntity source) {
        var target = new Trainer();
        copyUser(source, target);
        target.setSpecialization(toType(source.getSpecialization()));
        return target;
    }

    static Training toDomain(TrainingEntity source) {
        var target = new Training();
        target.setTrainingId(source.getTrainingId());
        target.setTrainees(source.getTrainees().stream().map(EntityMapper::toDomain).toList());
        target.setTrainer(toDomain(source.getTrainer()));
        target.setTrainingName(source.getTrainingName());
        target.setTrainingType(toType(source.getTrainingType()));
        target.setDate(source.getTrainingDate());
        target.setTrainingDuration(source.getTrainingDuration());
        return target;
    }

    private static TrainingType toType(TrainingTypeEntity source) {
        if (source == null) {
            throw new IllegalStateException("Training type must not be null");
        }
        return TrainingType.valueOf(source.getName());
    }
}
