package com.epam.dao.impl.dba;

import java.util.List;
import java.util.Optional;

import org.springframework.transaction.annotation.Transactional;

import com.epam.dao.TraineeDao;
import com.epam.dao.entity.TraineeEntity;
import com.epam.domain.Trainee;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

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
        entityManager.remove(DatabaseReferences.require(entityManager, TraineeEntity.class, trainee.getUserId()));
    }
}
