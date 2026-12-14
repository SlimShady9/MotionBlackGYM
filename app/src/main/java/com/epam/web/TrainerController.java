package com.epam.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;


import com.epam.dto.request.CreateTrainerRequest;
import com.epam.dto.response.TrainerResponse;
import com.epam.facade.GymFacade;
import com.epam.web.ApiModels.*;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class TrainerController {
    private final GymFacade facade;

    public TrainerController(GymFacade facade) { this.facade = facade; }

    @Operation(summary = "Register a trainer")
    @PostMapping("/trainers")
    public ResponseEntity<Registration> registerTrainer(@Valid @RequestBody RegisterTrainer request) {
        var created = facade.createTrainer(new CreateTrainerRequest(request.firstName(), request.lastName(),
            request.specialization()));
        var location = UriComponentsBuilder.fromPath("/api/trainers/{username}")
            .buildAndExpand(created.userName()).encode().toUri();
        return ResponseEntity.created(location).body(new Registration(created.userName(), created.password()));
    }

    @Operation(summary = "Get a trainer profile")
    @GetMapping("/trainers/{username}")
    public TrainerProfile getTrainer(@PathVariable String username) {
        return trainerProfile(facade.getTrainerByUsername(username));
    }

    @Operation(summary = "Replace a trainer profile")
    @PutMapping("/trainers/{username}")
    public TrainerProfile updateTrainer(@PathVariable String username, @Valid @RequestBody TrainerUpdate request) {
        var trainees = facade.getTraineesAssignedToTrainer(username).stream()
            .map(t -> new TraineeSummary(t.userName(), t.firstName(), t.lastName())).toList();
        var trainer = facade.updateTrainerProfile(username, request.firstName(), request.lastName(), request.isActive());
        return new TrainerProfile(trainer.userName(), trainer.firstName(), trainer.lastName(), trainer.specialization(),
            trainer.isActive(), trainees);
    }

    @Operation(summary = "Activate or deactivate a trainer")
    @PatchMapping("/trainers/{username}/status")
    public ResponseEntity<Void> trainerStatus(@PathVariable String username, @Valid @RequestBody Status request) {
        var id = facade.getTrainerByUsername(username).userId();
        if (request.isActive()) facade.activateTrainer(id);
        else facade.deactivateTrainer(id);
        return ResponseEntity.ok().build();
    }

    private TrainerProfile trainerProfile(TrainerResponse trainer) {
        return new TrainerProfile(trainer.userName(), trainer.firstName(), trainer.lastName(), trainer.specialization(),
            trainer.isActive(), facade.getTraineesAssignedToTrainer(trainer.userName()).stream()
                .map(t -> new TraineeSummary(t.userName(), t.firstName(), t.lastName())).toList());
    }
}
