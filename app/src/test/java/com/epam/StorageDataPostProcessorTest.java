package com.epam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.epam.config.StorageDataPostProcessor;
import com.epam.domain.Trainee;
import com.epam.domain.Trainer;
import com.epam.domain.Training;

class StorageDataPostProcessorTest {

    @TempDir
    Path tempDir;

    @Test
    void loadsConfiguredFilesAndLinksEntities() throws IOException {
        var traineesFile = writeFile("trainees.json", """
            [{"userId": 10, "firstName": "External"}, {"userId": 11, "firstName": "Second"}]
            """);
        var trainersFile = writeFile("trainers.json", """
            [{"userId": 20, "firstName": "Coach"}]
            """);
        var trainingsFile = writeFile("trainings.json", """
            [{"trainingId": 30, "traineeIds": [10, 11], "trainerId": 20}]
            """);
        var processor = new StorageDataPostProcessor(
            traineesFile.toUri().toString(), trainersFile.toUri().toString(), trainingsFile.toUri().toString()
        );
        var trainees = new HashMap<Integer, Trainee>();
        var trainers = new HashMap<Integer, Trainer>();
        var trainings = new HashMap<Integer, Training>();

        processor.postProcessAfterInitialization(trainees, "traineeData");
        processor.postProcessAfterInitialization(trainers, "trainerData");
        processor.postProcessAfterInitialization(trainings, "trainingData");

        assertEquals("External", trainees.get(10).getFirstName());
        assertSame(trainees.get(10), trainings.get(30).getTrainees().get(0));
        assertSame(trainees.get(11), trainings.get(30).getTrainees().get(1));
        assertSame(trainers.get(20), trainings.get(30).getTrainer());
    }

    @Test
    void rejectsDuplicateIdsBeforePopulatingStorage() throws IOException {
        var trainees = writeFile("duplicates.json", """
            [{"userId": 10}, {"userId": 10}]
            """);
        var empty = writeFile("empty.json", "[]");
        var processor = new StorageDataPostProcessor(
            trainees.toUri().toString(), empty.toUri().toString(), empty.toUri().toString()
        );
        var storage = new HashMap<Integer, Trainee>();

        var error = assertThrows(
            IllegalStateException.class,
            () -> processor.postProcessAfterInitialization(storage, "traineeData")
        );
        assertTrue(error.getMessage().contains("Duplicate trainee ID"));
        assertTrue(storage.isEmpty());
    }

    @Test
    void duplicateUserIdsDoNotPopulateStorage() throws IOException {
        var trainees = writeFile("trainees.json", """
            [{"userId": 10}]
            """);
        var trainers = writeFile("trainers.json", """
            [{"userId": 10}]
            """);
        var trainings = writeFile("trainings.json", "[]");
        var processor = new StorageDataPostProcessor(
            trainees.toUri().toString(), trainers.toUri().toString(), trainings.toUri().toString()
        );
        var storage = new HashMap<Integer, Trainee>();

        assertThrows(
            IllegalStateException.class,
            () -> processor.postProcessAfterInitialization(storage, "traineeData")
        );
        assertTrue(storage.isEmpty());
    }

    @Test
    void rejectsMissingTrainingReferences() throws IOException {
        var empty = writeFile("empty.json", "[]");
        var trainings = writeFile("trainings.json", """
            [{"trainingId": 30, "traineeIds": [10], "trainerId": 20}]
            """);
        var processor = new StorageDataPostProcessor(
            empty.toUri().toString(), empty.toUri().toString(), trainings.toUri().toString()
        );

        var error = assertThrows(
            IllegalStateException.class,
            () -> processor.postProcessAfterInitialization(new HashMap<>(), "trainingData")
        );
        assertTrue(error.getMessage().contains("missing trainee ID: 10"));
    }

    @Test
    void rejectsInvalidInitialTrainingParticipants() throws IOException {
        var trainees = writeFile("trainees.json", "[{\"userId\": 10}]");
        var trainers = writeFile("trainers.json", "[{\"userId\": 20}]");
        for (var ids : List.of("[]", "[10,10]", "[10,null]", "null")) {
            var trainings = writeFile("trainings.json",
                "[{\"trainingId\": 30, \"traineeIds\": " + ids + ", \"trainerId\": 20}]");
            var processor = new StorageDataPostProcessor(
                trainees.toUri().toString(), trainers.toUri().toString(), trainings.toUri().toString()
            );
            var storage = new HashMap<Integer, Training>();
            assertThrows(IllegalStateException.class, () ->
                processor.postProcessAfterInitialization(storage, "trainingData")
            );
            assertTrue(storage.isEmpty());
        }
    }

    private Path writeFile(String name, String contents) throws IOException {
        return Files.writeString(tempDir.resolve(name), contents);
    }
}
