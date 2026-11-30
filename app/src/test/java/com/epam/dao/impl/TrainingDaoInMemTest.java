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
import com.epam.domain.exeception.AlreadyExistsException;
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
        var saved = training(1);
        dao.save(saved);
        assertSame(saved, dao.get(1).orElseThrow());
        assertEquals(1, dao.getAll().size());

        var updated = training(1);
        updated.setTrainingName("Updated");
        dao.update(updated);
        assertSame(updated, dao.get(1).orElseThrow());

        dao.delete(updated);
        assertTrue(dao.get(1).isEmpty());
        assertTrue(dao.getAll().isEmpty());
    }

    @Test
    void rejectsInvalidAndDuplicateSaves() {
        assertThrows(IllegalArgumentException.class, () -> dao.save(training(null)));

        dao.save(training(1));
        assertThrows(AlreadyExistsException.class, () -> dao.save(training(1)));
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
