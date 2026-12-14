package com.epam.config;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.epam.facade.GymFacade;
import com.epam.security.jwt.JwtService;
import com.epam.web.handler.ApiExceptionHandler;
import com.epam.web.AuthenticationController;
import com.epam.web.TraineeController;
import com.epam.web.TrainerController;
import com.epam.web.TrainingController;

@Configuration
@EnableWebMvc
public class WebConfig implements WebMvcConfigurer {
    @Bean
    public AuthenticationController authenticationController(
        GymFacade facade, JwtService jwtService, @Value("${security.jwt.lifetime}") Duration tokenLifetime
    ) {
        return new AuthenticationController(facade, jwtService, tokenLifetime);
    }

    @Bean
    public TraineeController traineeController(GymFacade facade) {
        return new TraineeController(facade);
    }

    @Bean
    public TrainerController trainerController(GymFacade facade) {
        return new TrainerController(facade);
    }

    @Bean
    public TrainingController trainingController(GymFacade facade) {
        return new TrainingController(facade);
    }

    @Bean
    public ApiExceptionHandler apiExceptionHandler() {
        return new ApiExceptionHandler();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/api/docs/**").addResourceLocations("classpath:/docs/");
    }
}
