package com.epam.dao.impl.dba;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import org.springframework.transaction.annotation.Transactional;

import com.epam.dao.TrainingDao;
import com.epam.dao.entity.TraineeEntity;
import com.epam.dao.entity.TrainerEntity;
import com.epam.dao.entity.TrainingEntity;
import com.epam.domain.Training;
import com.epam.domain.exeception.AlreadyExistsException;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Transactional
public class TrainingDbDao implements TrainingDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional(readOnly = true)
    public Optional<Training> get(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException("Training ID must not be null");
        }
        return Optional.ofNullable(entityManager.find(TrainingEntity.class, id)).map(EntityMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Training> getAll() {
        return entityManager.createQuery("select t from TrainingEntity t", TrainingEntity.class)
            .getResultList().stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public void save(Training training) {
        if (training.getTrainingId() == null) {
            throw new IllegalArgumentException("Training does not have id to store");
        }
        if (entityManager.find(TrainingEntity.class, training.getTrainingId()) != null) {
            throw new AlreadyExistsException(Training.class.getName(), training.getTrainingId().toString());
        }
        var entity = new TrainingEntity();
        entity.setTrainingId(training.getTrainingId());
        copyTraining(training, entity);
        entityManager.persist(entity);
    }

    @Override
    public void update(Training training) {
        var entity = DatabaseReferences.require(entityManager, TrainingEntity.class, training.getTrainingId());
        copyTraining(training, entity);
    }

    @Override
    public void delete(Training training) {
        entityManager.remove(DatabaseReferences.require(entityManager, TrainingEntity.class, training.getTrainingId()));
    }

    private void copyTraining(Training source, TrainingEntity target) {
        if (source.getTrainees() == null || source.getTrainees().isEmpty()
            || source.getTrainees().stream().anyMatch(t -> t == null || t.getUserId() == null)) {
            throw new IllegalArgumentException("Training must have at least one valid trainee");
        }
        var ids = source.getTrainees().stream().map(t -> t.getUserId()).toList();
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new IllegalArgumentException("Training trainee IDs must be unique");
        }
        if (source.getTrainer() == null) {
            throw new IllegalArgumentException("Training must have a trainer");
        }
        var trainees = ids.stream()
            .map(id -> DatabaseReferences.require(entityManager, TraineeEntity.class, id)).toList();
        var trainer = DatabaseReferences.require(entityManager, TrainerEntity.class, source.getTrainer().getUserId());
        var type = DatabaseReferences.trainingType(entityManager, source.getTrainingType());
        target.setTrainees(trainees);
        target.setTrainer(trainer);
        target.setTrainingType(type);
        target.setTrainingName(source.getTrainingName());
        target.setTrainingDate(source.getDate());
        target.setTrainingDuration(source.getTrainingDuration());
    }
}
