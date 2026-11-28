package com.epam.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.epam.facade.GymFacade;
import com.epam.service.TraineeService;
import com.epam.service.TrainerService;
import com.epam.service.TrainingService;
import com.epam.service.util.PasswordGenerator;
import com.epam.service.util.UsernameGenerator;


/**
 * ServiceConfig
 */
@Configuration
public class ServiceConfig {

    @Bean
    public PasswordGenerator passwordGenerator() {
        return new PasswordGenerator();
    }

    @Bean
    public UsernameGenerator usernameGenerator() {
        return new UsernameGenerator();
    }

    @Bean
    public TraineeService traineeService() {
        return new TraineeService();
    }

    @Bean
    public TrainerService trainerService() {
        return new TrainerService();
    }

    @Bean
    public TrainingService trainingService() {
        return new TrainingService();
    }

    @Bean
    public GymFacade gymFacade(
        TraineeService traineeService,
        TrainerService trainerService,
        TrainingService trainingService
    ) {
        return new GymFacade(traineeService, trainerService, trainingService);
    }
}
