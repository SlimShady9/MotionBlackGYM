package com.epam.dao.impl.dba;

import java.util.List;
import java.util.Optional;

import org.springframework.transaction.annotation.Transactional;

import com.epam.dao.TrainerDao;
import com.epam.dao.entity.TrainerEntity;
import com.epam.domain.Trainer;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Transactional
public class TrainerDbDao implements TrainerDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional(readOnly = true)
    public Optional<Trainer> get(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException("Trainer ID must not be null");
        }
        return Optional.ofNullable(entityManager.find(TrainerEntity.class, id)).map(EntityMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Trainer> getAll() {
        return entityManager.createQuery("select t from TrainerEntity t", TrainerEntity.class)
            .getResultList().stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public void save(Trainer trainer) {
        if (trainer.getUserId() != null) {
            throw new IllegalArgumentException("Trainer should not contain id for saving");
        }
        var specialization = DatabaseReferences.trainingType(entityManager, trainer.getSpecialization());
        var entity = new TrainerEntity();
        EntityMapper.copyUser(trainer, entity);
        entity.setSpecialization(specialization);
        entityManager.persist(entity);
        trainer.setUserId(entity.getUserId());
    }

    @Override
    public void update(Trainer trainer) {
        var entity = DatabaseReferences.require(entityManager, TrainerEntity.class, trainer.getUserId());
        var specialization = DatabaseReferences.trainingType(entityManager, trainer.getSpecialization());
        EntityMapper.copyUser(trainer, entity);
        entity.setSpecialization(specialization);
    }

    @Override
    public void delete(Trainer trainer) {
        entityManager.remove(DatabaseReferences.require(entityManager, TrainerEntity.class, trainer.getUserId()));
    }
}
