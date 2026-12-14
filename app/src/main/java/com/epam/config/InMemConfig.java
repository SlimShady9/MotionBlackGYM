package com.epam.config;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.epam.dao.TraineeDao;
import com.epam.dao.LoginAttemptDao;
import com.epam.dao.RevokedTokenDao;
import com.epam.dao.TrainerDao;
import com.epam.dao.TrainingDao;
import com.epam.dao.TrainingTypeDao;
import com.epam.dao.impl.mem.TraineeDaoInMem;
import com.epam.dao.impl.mem.LoginAttemptDaoInMem;
import com.epam.dao.impl.mem.RevokedTokenDaoInMem;
import com.epam.dao.impl.mem.TrainerDaoInMem;
import com.epam.dao.impl.mem.TrainingDaoInMem;
import com.epam.dao.impl.mem.TrainingTypeDaoInMem;
import com.epam.domain.Trainee;
import com.epam.domain.Trainer;
import com.epam.domain.Training;
import com.epam.storage.UserIdGenerator;

/**
 * InMemConfig
 */
@Configuration
@Profile("in-memory")
public class InMemConfig {

    @Bean
    public RevokedTokenDao revokedTokenDao() {
        return new RevokedTokenDaoInMem();
    }

    @Bean
    public LoginAttemptDao loginAttemptDao(TraineeDao traineeDao, TrainerDao trainerDao) {
        return new LoginAttemptDaoInMem(traineeDao, trainerDao);
    }

    @Bean
    public static StorageDataPostProcessor storageDataPostProcessor(
        @Value("${storage.trainees-path}") String traineesPath,
        @Value("${storage.trainers-path}") String trainersPath,
        @Value("${storage.trainings-path}") String trainingsPath
    ) {
        return new StorageDataPostProcessor(traineesPath, trainersPath, trainingsPath);
    }

    @Bean
    public Map<Integer, Training> trainingData() {
        return new HashMap<>();
    }

    @Bean
    public Map<Integer, Trainee> traineeData() {
        return new HashMap<>();
    }

    @Bean
    public Map<Integer, Trainer> trainerData() {
        return new HashMap<>();
    }

    @Bean
    public UserIdGenerator userIdGenerator() {
        return new UserIdGenerator(
            trainerData(),
            traineeData()
        );
    }

    @Bean
    public TrainingDao trainingDao() {
        return new TrainingDaoInMem();
    }

    @Bean
    public TrainingTypeDao trainingTypeDao() {
        return new TrainingTypeDaoInMem();
    }

    @Bean
    public TrainerDao trainerDao() {
        return new TrainerDaoInMem();
    }

    @Bean
    public TraineeDao traineeDao() {
        return new TraineeDaoInMem();
    }


}
