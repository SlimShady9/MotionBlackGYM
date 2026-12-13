package com.epam.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.epam.dao.TraineeDao;
import com.epam.dao.TrainerDao;
import com.epam.dao.TrainingDao;
import com.epam.domain.Trainee;
import com.epam.domain.Trainer;
import com.epam.domain.Training;
import com.epam.domain.exeception.EntityNotFoundException;
import com.epam.domain.exeception.StateConflictException;

class TraineeServiceMockitoTest {
    private final TraineeDao traineeDao = mock(TraineeDao.class);
    private final TrainerDao trainerDao = mock(TrainerDao.class);
    private final TrainingDao trainingDao = mock(TrainingDao.class);
    private final TraineeService service = new TraineeService();

    @BeforeEach
    void setUp() {
        service.setTraineeDao(traineeDao);
        service.setTrainerDao(trainerDao);
        service.setTrainingDao(trainingDao);
    }

    @Test
    void assignsRequestedTrainersToTrainee() {
        var trainee = trainee(1);
        var trainer = trainer(2);
        when(traineeDao.findByUsername("trainee")).thenReturn(Optional.of(trainee));
        when(trainerDao.findByUsername("trainer")).thenReturn(Optional.of(trainer));

        service.updateAssignedTrainers("trainee", List.of("trainer"));

        verify(traineeDao).replaceAssignedTrainers(1, List.of(trainer));
    }

    @Test
    void rejectsDuplicateTrainersWithoutReplacingAssignments() {
        when(traineeDao.findByUsername("trainee")).thenReturn(Optional.of(trainee(1)));
        when(trainerDao.findByUsername("trainer")).thenReturn(Optional.of(trainer(2)));

        assertThrows(IllegalArgumentException.class,
            () -> service.updateAssignedTrainers("trainee", List.of("trainer", "trainer")));

        verify(traineeDao, never()).replaceAssignedTrainers(
            org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsMissingTrainerWithoutReplacingAssignments() {
        when(traineeDao.findByUsername("trainee")).thenReturn(Optional.of(trainee(1)));
        when(trainerDao.findByUsername("missing")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
            () -> service.updateAssignedTrainers("trainee", List.of("missing")));

        verify(traineeDao, never()).replaceAssignedTrainers(
            org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void preventsDeletionWhenTraineeHasTraining() {
        var trainee = trainee(1);
        var training = new Training();
        training.setTrainees(List.of(trainee));
        when(traineeDao.get(1)).thenReturn(Optional.of(trainee));
        when(trainingDao.getAll()).thenReturn(List.of(training));

        assertThrows(IllegalStateException.class, () -> service.deleteTrainee(1));

        verify(traineeDao, never()).delete(trainee);
    }

    @Test
    void deletingByUsernameRemovesAssociatedTrainingsBeforeTrainee() {
        var trainee = trainee(1);
        var training = new Training();
        when(traineeDao.findByUsername("trainee")).thenReturn(Optional.of(trainee));
        when(trainingDao.findForTrainee(1, null, null, null, null)).thenReturn(List.of(training));

        service.deleteTraineeByUsername("trainee");

        var order = org.mockito.Mockito.inOrder(trainingDao, traineeDao);
        order.verify(trainingDao).delete(training);
        order.verify(traineeDao).delete(trainee);
    }

    @Test
    void repeatedActivationDoesNotUpdateTrainee() {
        var trainee = trainee(1);
        trainee.setIsActive(true);
        when(traineeDao.get(1)).thenReturn(Optional.of(trainee));

        assertThrows(StateConflictException.class, () -> service.activateTrainee(1));

        verify(traineeDao, never()).update(trainee);
    }

    private static Trainee trainee(int id) {
        var trainee = new Trainee();
        trainee.setUserId(id);
        return trainee;
    }

    private static Trainer trainer(int id) {
        var trainer = new Trainer();
        trainer.setUserId(id);
        return trainer;
    }
}
