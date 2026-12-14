package com.epam.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.epam.dao.TraineeDao;
import com.epam.dao.LoginAttemptDao;
import com.epam.dao.RevokedTokenDao;
import com.epam.dao.TrainerDao;
import com.epam.facade.GymFacade;
import com.epam.security.AuthenticationAspect;
import com.epam.service.AuthenticationService;
import com.epam.service.LoginAttemptService;
import com.epam.service.RevokedTokenService;
import com.epam.service.TraineeService;
import com.epam.service.TrainerService;
import com.epam.service.TrainingService;
import com.epam.service.util.PasswordGenerator;
import com.epam.service.util.PasswordHasher;
import com.epam.service.util.UsernameGenerator;

import io.micrometer.core.instrument.MeterRegistry;

/**
 * ServiceConfig
 */
@Configuration
@EnableAspectJAutoProxy
@EnableScheduling
public class ServiceConfig {

    @Bean
    public LoginAttemptService loginAttemptService(LoginAttemptDao loginAttemptDao) {
        return new LoginAttemptService(loginAttemptDao, Clock.systemUTC());
    }

    @Bean
    public RevokedTokenService revokedTokenService(RevokedTokenDao revokedTokenDao) {
        return new RevokedTokenService(revokedTokenDao, Clock.systemUTC());
    }

    @Bean
    public PasswordGenerator passwordGenerator() {
        return new PasswordGenerator();
    }

    @Bean
    public PasswordHasher passwordHasher() {
        return new PasswordHasher();
    }

    @Bean
    public UsernameGenerator usernameGenerator() {
        return new UsernameGenerator();
    }

    @Bean
    public OperationMonitoringAspect operationMonitoringAspect(MeterRegistry meterRegistry) {
        return new OperationMonitoringAspect(meterRegistry);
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
    public AuthenticationService authenticationService(
        TraineeDao traineeDao, TrainerDao trainerDao, PasswordHasher passwordHasher
    ) {
        return new AuthenticationService(traineeDao, trainerDao, passwordHasher);
    }

    @Bean
    @Profile("local")
    public AuthenticationAspect authenticationAspect(MeterRegistry meterRegistry) {
        return new AuthenticationAspect(meterRegistry);
    }

    @Bean
    public GymFacade gymFacade(
        TraineeService traineeService,
        TrainerService trainerService,
        TrainingService trainingService,
        AuthenticationService authenticationService,
        RevokedTokenService revokedTokenService
    ) {
        return new GymFacade(traineeService, trainerService, trainingService, authenticationService, revokedTokenService);
    }
}
