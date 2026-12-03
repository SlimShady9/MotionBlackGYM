package com.epam.web;

import java.net.URI;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import com.epam.domain.TrainingType;
import com.epam.dto.request.ChangePasswordRequest;
import com.epam.dto.request.CreateTraineeRequest;
import com.epam.dto.request.CreateTrainerRequest;
import com.epam.dto.request.CreateTrainingRequest;
import com.epam.dto.request.Credentials;
import com.epam.dto.request.TraineeTrainingFilter;
import com.epam.dto.request.TrainerTrainingFilter;
import com.epam.dto.request.UpdateTraineeRequest;
import com.epam.dto.response.TraineeResponse;
import com.epam.dto.response.TrainerResponse;
import com.epam.facade.GymFacade;
import com.epam.web.ApiModels.*;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class GymController {
    private final GymFacade facade;

    public GymController(GymFacade facade) { this.facade = facade; }

    @Operation(summary = "Register a trainee")
    @PostMapping("/trainees")
    public ResponseEntity<Registration> registerTrainee(@Valid @RequestBody RegisterTrainee request) {
        var created = facade.createTrainee(new CreateTraineeRequest(request.firstName(), request.lastName(),
            request.dateOfBirth(), request.address()));
        return ResponseEntity.created(location("/api/trainees/{username}", created.userName()))
            .body(new Registration(created.userName(), created.password()));
    }

    @Operation(summary = "Register a trainer")
    @PostMapping("/trainers")
    public ResponseEntity<Registration> registerTrainer(@Valid @RequestBody RegisterTrainer request) {
        var created = facade.createTrainer(new CreateTrainerRequest(request.firstName(), request.lastName(),
            request.specialization()));
        return ResponseEntity.created(location("/api/trainers/{username}", created.userName()))
            .body(new Registration(created.userName(), created.password()));
    }

    @Operation(summary = "Verify credentials")
    @GetMapping("/authentication")
    public ResponseEntity<Void> login(@RequestAttribute(RequestFilter.CREDENTIALS) Credentials credentials) {
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Change a password")
    @PutMapping("/users/{username}/password")
    public ResponseEntity<Void> changePassword(@RequestAttribute(RequestFilter.CREDENTIALS) Credentials credentials,
        @PathVariable String username, @Valid @RequestBody PasswordChange request) {
        if (!Objects.equals(username, credentials.username())) {
            throw new IllegalArgumentException("The authenticated username must match the requested user");
        }
        facade.changePassword(new ChangePasswordRequest(username, request.oldPassword(), request.newPassword()));
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Get a trainee profile")
    @GetMapping("/trainees/{username}")
    public TraineeProfile getTrainee(@RequestAttribute(RequestFilter.CREDENTIALS) Credentials credentials,
        @PathVariable String username) {
        return traineeProfile(credentials, facade.getTraineeByUsername(credentials, username));
    }

    @Operation(summary = "Replace a trainee profile")
    @PutMapping("/trainees/{username}")
    public TraineeProfile updateTrainee(@RequestAttribute(RequestFilter.CREDENTIALS) Credentials credentials,
        @PathVariable String username, @Valid @RequestBody TraineeUpdate request) {
        var assigned = facade.getAssignedTrainers(credentials, username).stream().map(GymController::trainerSummary).toList();
        var updated = facade.updateTraineeProfile(credentials, username,
            new UpdateTraineeRequest(null, request.firstName(), request.lastName(), request.dateOfBirth(), request.address()),
            request.isActive());
        // Read assignments before the update so a user can deactivate their own profile.
        return new TraineeProfile(updated.userName(), updated.firstName(), updated.lastName(), updated.dateOfBirth(),
            updated.address(), updated.isActive(), assigned);
    }

    @Operation(summary = "Delete a trainee and associated trainings")
    @DeleteMapping("/trainees/{username}")
    public ResponseEntity<Void> deleteTrainee(@RequestAttribute(RequestFilter.CREDENTIALS) Credentials credentials,
        @PathVariable String username) {
        facade.deleteTraineeByUsername(credentials, username);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Get a trainer profile")
    @GetMapping("/trainers/{username}")
    public TrainerProfile getTrainer(@RequestAttribute(RequestFilter.CREDENTIALS) Credentials credentials,
        @PathVariable String username) {
        return trainerProfile(credentials, facade.getTrainerByUsername(credentials, username));
    }

    @Operation(summary = "Replace a trainer profile")
    @PutMapping("/trainers/{username}")
    public TrainerProfile updateTrainer(@RequestAttribute(RequestFilter.CREDENTIALS) Credentials credentials,
        @PathVariable String username, @Valid @RequestBody TrainerUpdate request) {
        var trainees = facade.getTraineesAssignedToTrainer(credentials, username).stream()
            .map(t -> new TraineeSummary(t.userName(), t.firstName(), t.lastName())).toList();
        var trainer = facade.updateTrainerProfile(credentials, username, request.firstName(), request.lastName(), request.isActive());
        return new TrainerProfile(trainer.userName(), trainer.firstName(), trainer.lastName(), trainer.specialization(),
            trainer.isActive(), trainees);
    }

    @Operation(summary = "List active trainers not assigned to a trainee")
    @GetMapping("/trainees/{username}/available-trainers")
    public List<TrainerSummary> availableTrainers(@RequestAttribute(RequestFilter.CREDENTIALS) Credentials credentials,
        @PathVariable String username) {
        return facade.getUnassignedTrainers(credentials, username).stream().map(GymController::trainerSummary).toList();
    }

    @Operation(summary = "Replace trainers assigned to a trainee")
    @PutMapping("/trainees/{username}/trainers")
    public List<TrainerSummary> updateAssignments(@RequestAttribute(RequestFilter.CREDENTIALS) Credentials credentials,
        @PathVariable String username, @Valid @RequestBody TrainerAssignments request) {
        facade.updateAssignedTrainers(credentials, username, request.trainers().stream().map(TrainerReference::username).toList());
        return facade.getAssignedTrainers(credentials, username).stream().map(GymController::trainerSummary).toList();
    }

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

    @Operation(summary = "Activate or deactivate a trainee")
    @PatchMapping("/trainees/{username}/status")
    public ResponseEntity<Void> traineeStatus(@RequestAttribute(RequestFilter.CREDENTIALS) Credentials credentials,
        @PathVariable String username, @Valid @RequestBody Status request) {
        var id = facade.getTraineeByUsername(credentials, username).userId();
        if (request.isActive()) facade.activateTrainee(credentials, id);
        else facade.deactivateTrainee(credentials, id);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Activate or deactivate a trainer")
    @PatchMapping("/trainers/{username}/status")
    public ResponseEntity<Void> trainerStatus(@RequestAttribute(RequestFilter.CREDENTIALS) Credentials credentials,
        @PathVariable String username, @Valid @RequestBody Status request) {
        var id = facade.getTrainerByUsername(credentials, username).userId();
        if (request.isActive()) facade.activateTrainer(credentials, id);
        else facade.deactivateTrainer(credentials, id);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "List the training type catalogue")
    @GetMapping("/training-types")
    public List<com.epam.dao.TrainingTypeDao.Entry> trainingTypes(
        @RequestAttribute(RequestFilter.CREDENTIALS) Credentials credentials) {
        return facade.getTrainingTypes(credentials);
    }

    private TraineeProfile traineeProfile(Credentials credentials, TraineeResponse trainee) {
        return new TraineeProfile(trainee.userName(), trainee.firstName(), trainee.lastName(), trainee.dateOfBirth(),
            trainee.address(), trainee.isActive(), facade.getAssignedTrainers(credentials, trainee.userName()).stream()
                .map(GymController::trainerSummary).toList());
    }

    private TrainerProfile trainerProfile(Credentials credentials, TrainerResponse trainer) {
        return new TrainerProfile(trainer.userName(), trainer.firstName(), trainer.lastName(), trainer.specialization(),
            trainer.isActive(), facade.getTraineesAssignedToTrainer(credentials, trainer.userName()).stream()
                .map(t -> new TraineeSummary(t.userName(), t.firstName(), t.lastName())).toList());
    }

    private static TrainerSummary trainerSummary(TrainerResponse trainer) {
        return new TrainerSummary(trainer.userName(), trainer.firstName(), trainer.lastName(), trainer.specialization());
    }

    private static URI location(String path, String username) {
        return UriComponentsBuilder.fromPath(path).buildAndExpand(username).encode().toUri();
    }
}
