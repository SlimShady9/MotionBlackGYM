package com.epam.dao.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.epam.dao.impl.mem.TrainerDaoInMem;
import com.epam.domain.Trainer;
import com.epam.domain.exeception.EntityNotFoundException;
import com.epam.storage.UserIdGenerator;

class TrainerDaoInMemTest {

    private final Map<Integer, Trainer> data = new HashMap<>();
    private TrainerDaoInMem dao;

    @BeforeEach
    void setUp() {
        dao = new TrainerDaoInMem();
        dao.setTrainerData(data);
        dao.setUserIdGenerator(new UserIdGenerator(data, new HashMap<>()));
    }

    @Test
    void supportsCrudOperations() {
        var saved = trainer(null);
        dao.save(saved);
        assertEquals(1, saved.getUserId());
        assertSame(saved, dao.get(1).orElseThrow());
        assertEquals(1, dao.getAll().size());

        var updated = trainer(1);
        updated.setFirstName("Updated");
        dao.update(updated);
        assertSame(updated, dao.get(1).orElseThrow());

        dao.delete(updated);
        assertTrue(dao.get(1).isEmpty());
        assertTrue(dao.getAll().isEmpty());
    }

    @Test
    void rejectsSavingTrainerWithExistingId() {
        assertThrows(IllegalArgumentException.class, () -> dao.save(trainer(1)));
        assertTrue(data.isEmpty());
    }

    @Test
    void findsTrainersByUsername() {
        var saved = trainer(null);
        saved.setUserName("coach.trainer");
        dao.save(saved);
        dao.save(trainer(null));

        assertSame(saved, dao.findByUsername("coach.trainer").orElseThrow());
        assertTrue(dao.findByUsername("missing.trainer").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> dao.findByUsername(null));
        assertThrows(IllegalArgumentException.class, () -> dao.findByUsername(" \t"));
    }

    @Test
    void rejectsUpdatingOrDeletingMissingTrainers() {
        var missing = trainer(99);
        assertThrows(EntityNotFoundException.class, () -> dao.update(missing));
        assertThrows(EntityNotFoundException.class, () -> dao.delete(missing));
    }

    private static Trainer trainer(Integer id) {
        var trainer = new Trainer();
        trainer.setUserId(id);
        return trainer;
    }
}
