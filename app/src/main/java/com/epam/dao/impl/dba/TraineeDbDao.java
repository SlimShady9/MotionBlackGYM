package com.epam.dao.impl.dba;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.transaction.annotation.Transactional;

import com.epam.dao.TraineeDao;
import com.epam.dao.entity.TraineeEntity;
import com.epam.dao.entity.TrainerEntity;
import com.epam.domain.Trainee;
import com.epam.domain.Trainer;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;

@Transactional
public class TraineeDbDao implements TraineeDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional(readOnly = true)
    public Optional<Trainee> get(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException("Trainee ID must not be null");
        }
        return Optional.ofNullable(entityManager.find(TraineeEntity.class, id)).map(EntityMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Trainee> getAll() {
        return entityManager.createQuery("select t from TraineeEntity t", TraineeEntity.class)
            .getResultList().stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public void save(Trainee trainee) {
        if (trainee.getUserId() != null) {
            throw new IllegalArgumentException("Trainee should not contain id for saving");
        }
        var entity = new TraineeEntity();
        EntityMapper.copyTrainee(trainee, entity);
        entityManager.persist(entity);
        trainee.setUserId(entity.getUserId());
    }

    @Override
    public void update(Trainee trainee) {
        var entity = DatabaseReferences.require(entityManager, TraineeEntity.class, trainee.getUserId());
        EntityMapper.copyTrainee(trainee, entity);
    }

    @Override
    public void delete(Trainee trainee) {
        entityManager.flush();
        entityManager.remove(DatabaseReferences.require(entityManager, TraineeEntity.class, trainee.getUserId()));
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Integer> getAssignedTrainerIds(Integer traineeId) {
        var trainee = DatabaseReferences.require(entityManager, TraineeEntity.class, traineeId);
        return trainee.getTrainers().stream().map(TrainerEntity::getUserId).collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public void replaceAssignedTrainers(Integer traineeId, List<Trainer> trainers) {
        var trainee = DatabaseReferences.require(entityManager, TraineeEntity.class, traineeId);
        var entities = trainers.stream()
            .map(trainer -> DatabaseReferences.require(entityManager, TrainerEntity.class, trainer.getUserId()))
            .collect(Collectors.toSet());
        trainee.getTrainers().clear();
        trainee.getTrainers().addAll(entities);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Trainee> findByUsername(String userName) {
        if (userName == null || userName.isBlank()) {
            throw new IllegalArgumentException("Trainee username must not be blank");
        }
        final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        final CriteriaQuery<TraineeEntity> cr = cb.createQuery(TraineeEntity.class);
        final Root<TraineeEntity> root = cr.from(TraineeEntity.class);

        cr.select(root).where(cb.equal(root.get("userName"), userName));
        return entityManager.createQuery(cr).getResultList().stream()
            .findFirst()
            .map(EntityMapper::toDomain);
    }



}
