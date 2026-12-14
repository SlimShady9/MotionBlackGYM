package com.epam.web;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;


import com.epam.dto.request.CreateTraineeRequest;
import com.epam.dto.request.UpdateTraineeRequest;
import com.epam.dto.response.TraineeResponse;
import com.epam.dto.response.TrainerResponse;
import com.epam.facade.GymFacade;
import com.epam.web.ApiModels.*;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class TraineeController {
    private final GymFacade facade;

    public TraineeController(GymFacade facade) { this.facade = facade; }

    @Operation(summary = "Register a trainee")
    @PostMapping("/trainees")
    public ResponseEntity<Registration> registerTrainee(@Valid @RequestBody RegisterTrainee request) {
        var created = facade.createTrainee(new CreateTraineeRequest(request.firstName(), request.lastName(),
            request.dateOfBirth(), request.address()));
        var location = UriComponentsBuilder.fromPath("/api/trainees/{username}")
            .buildAndExpand(created.userName()).encode().toUri();
        return ResponseEntity.created(location).body(new Registration(created.userName(), created.password()));
    }

    @Operation(summary = "Get a trainee profile")
    @GetMapping("/trainees/{username}")
    public TraineeProfile getTrainee(@PathVariable String username) {
        return traineeProfile(facade.getTraineeByUsername(username));
    }

    @Operation(summary = "Replace a trainee profile")
    @PutMapping("/trainees/{username}")
    public TraineeProfile updateTrainee(@PathVariable String username, @Valid @RequestBody TraineeUpdate request) {
        var assigned = facade.getAssignedTrainers(username).stream().map(TraineeController::trainerSummary).toList();
        var updated = facade.updateTraineeProfile(username,
            new UpdateTraineeRequest(null, request.firstName(), request.lastName(), request.dateOfBirth(), request.address()),
            request.isActive());
        // Read assignments before the update so a user can deactivate their own profile.
        return new TraineeProfile(updated.userName(), updated.firstName(), updated.lastName(), updated.dateOfBirth(),
            updated.address(), updated.isActive(), assigned);
    }

    @Operation(summary = "Delete a trainee and associated trainings")
    @DeleteMapping("/trainees/{username}")
    public ResponseEntity<Void> deleteTrainee(@PathVariable String username) {
        facade.deleteTraineeByUsername(username);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "List active trainers not assigned to a trainee")
    @GetMapping("/trainees/{username}/available-trainers")
    public List<TrainerSummary> availableTrainers(@PathVariable String username) {
        return facade.getUnassignedTrainers(username).stream().map(TraineeController::trainerSummary).toList();
    }

    @Operation(summary = "Replace trainers assigned to a trainee")
    @PutMapping("/trainees/{username}/trainers")
    public List<TrainerSummary> updateAssignments(@PathVariable String username, @Valid @RequestBody TrainerAssignments request) {
        facade.updateAssignedTrainers(username, request.trainers().stream().map(TrainerReference::username).toList());
        return facade.getAssignedTrainers(username).stream().map(TraineeController::trainerSummary).toList();
    }

    @Operation(summary = "Activate or deactivate a trainee")
    @PatchMapping("/trainees/{username}/status")
    public ResponseEntity<Void> traineeStatus(@PathVariable String username, @Valid @RequestBody Status request) {
        var id = facade.getTraineeByUsername(username).userId();
        if (request.isActive()) facade.activateTrainee(id);
        else facade.deactivateTrainee(id);
        return ResponseEntity.ok().build();
    }

    private TraineeProfile traineeProfile(TraineeResponse trainee) {
        return new TraineeProfile(trainee.userName(), trainee.firstName(), trainee.lastName(), trainee.dateOfBirth(),
            trainee.address(), trainee.isActive(), facade.getAssignedTrainers(trainee.userName()).stream()
                .map(TraineeController::trainerSummary).toList());
    }

    private static TrainerSummary trainerSummary(TrainerResponse trainer) {
        return new TrainerSummary(trainer.userName(), trainer.firstName(), trainer.lastName(), trainer.specialization());
    }
}
