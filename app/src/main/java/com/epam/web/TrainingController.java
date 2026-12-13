package com.epam.web;

import java.util.Date;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.epam.domain.TrainingType;
import com.epam.dto.request.CreateTrainingRequest;
import com.epam.dto.request.Credentials;
import com.epam.dto.request.TraineeTrainingFilter;
import com.epam.dto.request.TrainerTrainingFilter;
import com.epam.facade.GymFacade;
import com.epam.web.ApiModels.*;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class TrainingController {
    private final GymFacade facade;

    public TrainingController(GymFacade facade) { this.facade = facade; }

    @Operation(summary = "Find a trainee's trainings")
    @GetMapping("/trainees/{username}/trainings")
    public List<TraineeTraining> traineeTrainings(@RequestAttribute(RequestFilter.CREDENTIALS) Credentials credentials,
        @PathVariable String username, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Date from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Date to,
        @RequestParam(required = false) String trainerName, @RequestParam(required = false) TrainingType trainingType) {
        return facade.findTraineeTrainings(credentials, new TraineeTrainingFilter(username, from, to, trainerName, trainingType))
            .stream().map(training -> {
                var trainer = facade.getTrainer(credentials, training.trainerId());
                return new TraineeTraining(training.trainingName(), training.date(), training.trainingType(),
                    training.trainingDuration(), trainer.firstName() + " " + trainer.lastName());
            }).toList();
    }

    @Operation(summary = "Find a trainer's trainings")
    @GetMapping("/trainers/{username}/trainings")
    public List<TrainerTraining> trainerTrainings(@RequestAttribute(RequestFilter.CREDENTIALS) Credentials credentials,
        @PathVariable String username, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Date from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Date to,
        @RequestParam(required = false) String traineeName) {
        // Shared trainings retain all participant names instead of selecting one arbitrarily.
        return facade.findTrainerTrainings(credentials, new TrainerTrainingFilter(username, from, to, traineeName))
            .stream().map(training -> new TrainerTraining(training.trainingName(), training.date(), training.trainingType(),
                training.trainingDuration(), training.traineeIds().stream().map(id -> {
                    var trainee = facade.getTrainee(credentials, id);
                    return trainee.firstName() + " " + trainee.lastName();
                }).toList())).toList();
    }

    @Operation(summary = "Add a training")
    @PostMapping("/trainings")
    public ResponseEntity<Void> createTraining(@RequestAttribute(RequestFilter.CREDENTIALS) Credentials credentials,
        @Valid @RequestBody TrainingCreate request) {
        var trainee = facade.getTraineeByUsername(credentials, request.traineeUsername());
        var trainer = facade.getTrainerByUsername(credentials, request.trainerUsername());
        facade.createTraining(credentials, new CreateTrainingRequest(List.of(trainee.userId()), trainer.userId(),
            request.trainingName(), trainer.specialization(), request.trainingDate(), request.trainingDuration()));
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "List the training type catalogue")
    @GetMapping("/training-types")
    public List<com.epam.dao.TrainingTypeDao.Entry> trainingTypes(
        @RequestAttribute(RequestFilter.CREDENTIALS) Credentials credentials) {
        return facade.getTrainingTypes(credentials);
    }
}
