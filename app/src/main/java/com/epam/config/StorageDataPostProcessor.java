package com.epam.config;

import java.io.IOException;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.ResourceLoader;

import com.epam.domain.Trainee;
import com.epam.domain.Trainer;
import com.epam.domain.Training;
import com.epam.domain.TrainingType;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
public final class StorageDataPostProcessor implements BeanPostProcessor {

    private static final String TRAINEE_DATA_BEAN = "traineeData";
    private static final String TRAINER_DATA_BEAN = "trainerData";
    private static final String TRAINING_DATA_BEAN = "trainingData";

    private final String traineesPath;
    private final String trainersPath;
    private final String trainingsPath;
    private final ResourceLoader resourceLoader = new DefaultResourceLoader();
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    private LoadedStorage loadedStorage;

    public StorageDataPostProcessor(
        String traineesPath,
        String trainersPath,
        String trainingsPath
    ) {
        this.traineesPath = traineesPath;
        this.trainersPath = trainersPath;
        this.trainingsPath = trainingsPath;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        if (!isStorageBean(beanName)) {
            return bean;
        }
        if (!(bean instanceof Map<?, ?> storageMap)) {
            throw new IllegalStateException("Storage bean must be a Map: " + beanName);
        }

        if (loadedStorage == null) {
            loadedStorage = loadStorage();
        }

        switch (beanName) {
            case TRAINEE_DATA_BEAN -> populateStorage(storageMap, loadedStorage.trainees());
            case TRAINER_DATA_BEAN -> populateStorage(storageMap, loadedStorage.trainers());
            case TRAINING_DATA_BEAN -> populateStorage(storageMap, loadedStorage.trainings());
            default -> throw new IllegalStateException("Unexpected storage bean: " + beanName);
        }
        log.debug("Initialized storage bean {} with {} entries", beanName, storageMap.size());
        return bean;
    }

    private static boolean isStorageBean(String beanName) {
        return TRAINEE_DATA_BEAN.equals(beanName)
            || TRAINER_DATA_BEAN.equals(beanName)
            || TRAINING_DATA_BEAN.equals(beanName);
    }

    private LoadedStorage loadStorage() {
        log.debug("Loading initial storage data");
        try {
            var trainees = loadTrainees();
            var trainers = loadTrainers();
            for (var id : trainees.keySet()) {
                if (trainers.containsKey(id)) {
                    throw new IllegalStateException(
                        "Duplicate user ID across trainee and trainer initial data: " + id
                    );
                }
            }
            var trainings = loadTrainings(trainees, trainers);
            log.debug("Loaded initial storage data: {} trainees, {} trainers, {} trainings",
                trainees.size(), trainers.size(), trainings.size());
            return new LoadedStorage(trainees, trainers, trainings);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not load initial storage data", exception);
        }
    }

    private Map<Integer, Trainee> loadTrainees() throws IOException {
        var records = readList(traineesPath, new TypeReference<List<TraineeRecord>>() {});
        var trainees = new HashMap<Integer, Trainee>();

        for (var record : records) {
            var trainee = new Trainee();
            trainee.setUserId(record.userId());
            trainee.setFirstName(record.firstName());
            trainee.setLastName(record.lastName());
            trainee.setUserName(record.userName());
            trainee.setPassword(record.hashedPassword());
            trainee.setIsActive(record.active());
            trainee.setDateOfBirth(record.dateOfBirth());
            trainee.setAddress(record.address());
            addUnique(trainees, record.userId(), trainee, "trainee");
        }
        return trainees;
    }

    private Map<Integer, Trainer> loadTrainers() throws IOException {
        var records = readList(trainersPath, new TypeReference<List<TrainerRecord>>() {});
        var trainers = new HashMap<Integer, Trainer>();

        for (var record : records) {
            var trainer = new Trainer();
            trainer.setUserId(record.userId());
            trainer.setFirstName(record.firstName());
            trainer.setLastName(record.lastName());
            trainer.setUserName(record.userName());
            trainer.setPassword(record.hashedPassword());
            trainer.setIsActive(record.active());
            trainer.setSpecialization(record.specialization());
            addUnique(trainers, record.userId(), trainer, "trainer");
        }
        return trainers;
    }

    private Map<Integer, Training> loadTrainings(
        Map<Integer, Trainee> trainees,
        Map<Integer, Trainer> trainers
    ) throws IOException {
        var records = readList(trainingsPath, new TypeReference<List<TrainingRecord>>() {});
        var trainings = new HashMap<Integer, Training>();

        for (var record : records) {
            var traineeIds = record.traineeIds();
            if (traineeIds == null || traineeIds.isEmpty() || traineeIds.stream().anyMatch(Objects::isNull)) {
                throw new IllegalStateException("Training must have at least one valid trainee ID");
            }
            if (new HashSet<>(traineeIds).size() != traineeIds.size()) {
                throw new IllegalStateException("Training trainee IDs must be unique");
            }
            var participants = traineeIds.stream().map(id -> {
                var trainee = trainees.get(id);
                if (trainee == null) {
                    throw new IllegalStateException("Training references missing trainee ID: " + id);
                }
                return trainee;
            }).toList();
            var trainer = trainers.get(record.trainerId());
            if (trainer == null) {
                throw new IllegalStateException(
                    "Training references missing trainer ID: " + record.trainerId()
                );
            }

            var training = new Training();
            training.setTrainingId(record.trainingId());
            training.setTrainees(participants);
            training.setTrainer(trainer);
            training.setTrainingName(record.trainingName());
            training.setTrainingType(record.trainingType());
            training.setDate(record.date());
            training.setTrainingDuration(record.trainingDuration());
            addUnique(trainings, record.trainingId(), training, "training");
        }
        return trainings;
    }

    private <T> List<T> readList(String path, TypeReference<List<T>> type) throws IOException {
        var resource = resourceLoader.getResource(path);
        try (var input = resource.getInputStream()) {
            var records = jsonMapper.readValue(input, type);
            if (records == null) {
                throw new IllegalStateException("Expected a JSON array in storage file: " + path);
            }
            return records;
        }
    }

    private static <T> void addUnique(
        Map<Integer, T> destination,
        Integer id,
        T value,
        String entityName
    ) {
        if (id == null) {
            throw new IllegalStateException("Initial " + entityName + " data must have an ID");
        }
        if (destination.putIfAbsent(id, value) != null) {
            throw new IllegalStateException(
                "Duplicate " + entityName + " ID in initial data: " + id
            );
        }
    }


    @SuppressWarnings("unchecked")
	private static <T> void populateStorage(Map<?, ?> bean, Map<Integer, T> values) {
        var target = (Map<Integer, T>) bean;
        target.putAll(values);
    }

    private record LoadedStorage(
        Map<Integer, Trainee> trainees,
        Map<Integer, Trainer> trainers,
        Map<Integer, Training> trainings
    ) {}

    private record TraineeRecord(
        Integer userId,
        String firstName,
        String lastName,
        String userName,
        String hashedPassword,
        Boolean active,
        Date dateOfBirth,
        String address
    ) {}

    private record TrainerRecord(
        Integer userId,
        String firstName,
        String lastName,
        String userName,
        String hashedPassword,
        Boolean active,
        TrainingType specialization
    ) {}

    private record TrainingRecord(
        Integer trainingId,
        List<Integer> traineeIds,
        Integer trainerId,
        String trainingName,
        TrainingType trainingType,
        Date date,
        Long trainingDuration
    ) {}
}
