package com.epam.service.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.epam.dao.impl.mem.TraineeDaoInMem;
import com.epam.dao.impl.mem.TrainerDaoInMem;
import com.epam.domain.Trainee;
import com.epam.domain.Trainer;

class UsernameGeneratorTest {

    private final Map<Integer, Trainee> trainees = new HashMap<>();
    private final Map<Integer, Trainer> trainers = new HashMap<>();
    private final UsernameGenerator generator = new UsernameGenerator();

    @BeforeEach
    void setUp() {
        var traineeDao = new TraineeDaoInMem();
        traineeDao.setTraineeData(trainees);
        var trainerDao = new TrainerDaoInMem();
        trainerDao.setTrainerData(trainers);
        generator.setTraineeDao(traineeDao);
        generator.setTrainerDao(trainerDao);
    }

    @Test
    void joinsFirstAndLastNameWhenUsernameIsAvailable() {
        assertEquals("John.Smith", generator.generateUsername("John", "Smith"));
    }

    @Test
    void findsFirstAvailableSuffixAcrossBothDaosIgnoringCase() {
        var trainee = new Trainee();
        trainee.setUserName("john.smith");
        trainees.put(1, trainee);
        var trainer = new Trainer();
        trainer.setUserName("JOHN.SMITH1");
        trainers.put(2, trainer);

        assertEquals("John.Smith2", generator.generateUsername("John", "Smith"));
    }

    @Test
    void rejectsMissingOrBlankNames() {
        assertThrows(IllegalArgumentException.class, () -> generator.generateUsername(null, "Smith"));
        assertThrows(IllegalArgumentException.class, () -> generator.generateUsername("John", " "));
    }
}
