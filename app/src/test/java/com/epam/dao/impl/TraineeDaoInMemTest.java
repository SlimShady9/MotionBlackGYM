package com.epam.dao.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.epam.dao.impl.mem.TraineeDaoInMem;
import com.epam.domain.Trainee;
import com.epam.domain.exeception.EntityNotFoundException;
import com.epam.storage.UserIdGenerator;

class TraineeDaoInMemTest {

    private final Map<Integer, Trainee> data = new HashMap<>();
    private TraineeDaoInMem dao;

    @BeforeEach
    void setUp() {
        dao = new TraineeDaoInMem();
        dao.setTraineeData(data);
        dao.setUserGenerator(new UserIdGenerator(new HashMap<>(), data));
    }

    @Test
    void supportsCrudOperations() {
        var saved = trainee(null);
        dao.save(saved);
        assertEquals(1, saved.getUserId());
        assertSame(saved, dao.get(1).orElseThrow());
        assertEquals(1, dao.getAll().size());

        var updated = trainee(1);
        updated.setFirstName("Updated");
        dao.update(updated);
        assertSame(updated, dao.get(1).orElseThrow());

        dao.delete(updated);
        assertTrue(dao.get(1).isEmpty());
        assertTrue(dao.getAll().isEmpty());
    }

    @Test
    void rejectsSavingTraineeWithExistingId() {
        assertThrows(IllegalArgumentException.class, () -> dao.save(trainee(1)));
        assertTrue(data.isEmpty());
    }

    @Test
    void findsTraineesByUsername() {
        var saved = trainee(null);
        saved.setUserName("first.trainee");
        dao.save(saved);
        dao.save(trainee(null));

        assertSame(saved, dao.findByUsername("first.trainee").orElseThrow());
        assertTrue(dao.findByUsername("missing.trainee").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> dao.findByUsername(null));
        assertThrows(IllegalArgumentException.class, () -> dao.findByUsername(" \t"));
    }

    @Test
    void rejectsUpdatingOrDeletingMissingTrainees() {
        var missing = trainee(99);
        assertThrows(EntityNotFoundException.class, () -> dao.update(missing));
        assertThrows(EntityNotFoundException.class, () -> dao.delete(missing));
    }

    private static Trainee trainee(Integer id) {
        var trainee = new Trainee();
        trainee.setUserId(id);
        return trainee;
    }
}
