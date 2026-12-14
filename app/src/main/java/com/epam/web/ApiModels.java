package com.epam.web;

import java.util.Date;
import java.util.List;

import com.epam.domain.TrainingType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.PositiveOrZero;

public final class ApiModels {
    private ApiModels() {}

    public record RegisterTrainee(@NotBlank String firstName, @NotBlank String lastName,
        @PastOrPresent Date dateOfBirth, String address) {}
    public record RegisterTrainer(@NotBlank String firstName, @NotBlank String lastName,
        @NotNull TrainingType specialization) {}
    public record Registration(String username, String password) {
        @Override public String toString() { return "Registration[username=" + username + ", password=[REDACTED]]"; }
    }
    public record Login(@NotBlank String username, @NotBlank String password) {
        @Override public String toString() { return "Login[username=" + username + ", password=[REDACTED]]"; }
    }
    public record PasswordChange(@NotBlank String oldPassword, @NotBlank String newPassword) {
        @Override public String toString() { return "PasswordChange[REDACTED]"; }
    }
    public record TraineeUpdate(@NotBlank String firstName, @NotBlank String lastName,
        @PastOrPresent Date dateOfBirth, String address, @NotNull Boolean isActive) {}
    public record TrainerUpdate(@NotBlank String firstName, @NotBlank String lastName, @NotNull Boolean isActive) {}
    public record TrainerSummary(String username, String firstName, String lastName, TrainingType specialization) {}
    public record TraineeSummary(String username, String firstName, String lastName) {}
    public record TraineeProfile(String username, String firstName, String lastName, Date dateOfBirth,
        String address, Boolean isActive, List<TrainerSummary> trainers) {}
    public record TrainerProfile(String username, String firstName, String lastName, TrainingType specialization,
        Boolean isActive, List<TraineeSummary> trainees) {}
    public record TrainerReference(@NotBlank String username) {}
    public record TrainerAssignments(@NotNull List<@Valid @NotNull TrainerReference> trainers) {}
    public record TrainingCreate(@NotBlank String traineeUsername, @NotBlank String trainerUsername,
        @NotBlank String trainingName, @NotNull Date trainingDate, @NotNull @PositiveOrZero Long trainingDuration) {}
    public record Status(@NotNull Boolean isActive) {}
    public record TraineeTraining(String trainingName, Date trainingDate, TrainingType trainingType,
        Long trainingDuration, String trainerName) {}
    public record TrainerTraining(String trainingName, Date trainingDate, TrainingType trainingType,
        Long trainingDuration, List<String> traineeNames) {}
}
