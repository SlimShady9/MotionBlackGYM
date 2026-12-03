package com.epam.dao.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.epam.dao.impl.mem.TrainingDaoInMem;
import com.epam.domain.Training;
import com.epam.domain.exeception.EntityNotFoundException;

class TrainingDaoInMemTest {

    private final Map<Integer, Training> data = new HashMap<>();
    private TrainingDaoInMem dao;

    @BeforeEach
    void setUp() {
        dao = new TrainingDaoInMem();
        dao.setTrainingData(data);
    }

    @Test
    void supportsCrudOperations() {
        var saved = training(null);
        dao.save(saved);
        assertEquals(1, saved.getTrainingId());
        assertSame(saved, dao.get(saved.getTrainingId()).orElseThrow());
        assertEquals(1, dao.getAll().size());

        var updated = training(saved.getTrainingId());
        updated.setTrainingName("Updated");
        dao.update(updated);
        assertSame(updated, dao.get(saved.getTrainingId()).orElseThrow());

        dao.delete(updated);
        assertTrue(dao.get(saved.getTrainingId()).isEmpty());
        assertTrue(dao.getAll().isEmpty());
    }

    @Test
    void assignsNewIdsAndRejectsPreassignedIds() {
        var saved = training(null);
        dao.save(saved);

        assertThrows(IllegalArgumentException.class, () -> dao.save(training(saved.getTrainingId())));
    }

    @Test
    void doesNotReuseIdsAfterDeletingTheLatestTraining() {
        var first = training(null);
        dao.save(first);
        dao.delete(first);

        var next = training(null);
        dao.save(next);

        assertEquals(2, next.getTrainingId());
    }

    @Test
    void rejectsUpdatingOrDeletingMissingTrainings() {
        var missing = training(99);
        assertThrows(EntityNotFoundException.class, () -> dao.update(missing));
        assertThrows(EntityNotFoundException.class, () -> dao.delete(missing));
    }

    private static Training training(Integer id) {
        var training = new Training();
        training.setTrainingId(id);
        return training;
    }
}
