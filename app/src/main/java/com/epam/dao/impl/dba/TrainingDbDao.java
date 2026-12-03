package com.epam.dao.impl.dba;

import java.util.HashSet;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.transaction.annotation.Transactional;

import com.epam.dao.TrainingDao;
import com.epam.dao.entity.TraineeEntity;
import com.epam.dao.entity.TrainerEntity;
import com.epam.dao.entity.TrainingEntity;
import com.epam.domain.Training;
import com.epam.domain.TrainingType;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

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
    @Transactional(readOnly = true)
    public List<Training> findForTrainee(Integer traineeId, Date from, Date to, String trainerName, TrainingType type) {
        var cb = entityManager.getCriteriaBuilder();
        var query = cb.createQuery(TrainingEntity.class);
        var root = query.from(TrainingEntity.class);
        var predicates = new ArrayList<Predicate>();
        predicates.add(cb.equal(root.join("trainees").get("userId"), traineeId));
        addDates(cb, root, predicates, from, to);
        addName(cb, root.get("trainer"), predicates, trainerName);
        if (type != null) {
            predicates.add(cb.equal(root.get("trainingType").get("name"), type.name()));
        }
        query.select(root).distinct(true).where(predicates.toArray(Predicate[]::new));
        return entityManager.createQuery(query).getResultList().stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Training> findForTrainer(Integer trainerId, Date from, Date to, String traineeName) {
        var cb = entityManager.getCriteriaBuilder();
        var query = cb.createQuery(TrainingEntity.class);
        var root = query.from(TrainingEntity.class);
        var predicates = new ArrayList<Predicate>();
        predicates.add(cb.equal(root.get("trainer").get("userId"), trainerId));
        addDates(cb, root, predicates, from, to);
        if (traineeName != null) {
            addName(cb, root.join("trainees"), predicates, traineeName);
        }
        query.select(root).distinct(true).where(predicates.toArray(Predicate[]::new));
        return entityManager.createQuery(query).getResultList().stream().map(EntityMapper::toDomain).toList();
    }

    private static void addDates(
        CriteriaBuilder cb, Root<TrainingEntity> root, List<Predicate> predicates, Date from, Date to
    ) {
        if (from != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("trainingDate"), from));
        }
        if (to != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("trainingDate"), to));
        }
    }

    private static void addName(CriteriaBuilder cb, Path<?> user, List<Predicate> predicates, String name) {
        if (name != null) {
            var value = name.toLowerCase(Locale.ROOT);
            predicates.add(cb.or(
                cb.greaterThan(cb.locate(cb.lower(user.get("firstName")), value), 0),
                cb.greaterThan(cb.locate(cb.lower(user.get("lastName")), value), 0)
            ));
        }
    }

    @Override
    public void save(Training training) {
        if (training.getTrainingId() != null) {
            throw new IllegalArgumentException("Training should not contain id for saving");
        }
        var entity = new TrainingEntity();
        copyTraining(training, entity);
        entityManager.persist(entity);
        training.setTrainingId(entity.getTrainingId());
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
