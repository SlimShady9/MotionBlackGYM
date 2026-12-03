package com.epam.dao.impl.dba;

import java.util.List;
import java.util.Optional;

import org.springframework.transaction.annotation.Transactional;

import com.epam.dao.TrainerDao;
import com.epam.dao.entity.TrainerEntity;
import com.epam.domain.Trainer;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;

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
        entityManager.flush();
        entityManager.remove(DatabaseReferences.require(entityManager, TrainerEntity.class, trainer.getUserId()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Trainer> findByUsername(String userName) {
        if (userName == null || userName.isBlank()) {
            throw new IllegalArgumentException("Trainer username must not be blank");
        }
        final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        final CriteriaQuery<TrainerEntity> cr = cb.createQuery(TrainerEntity.class);
        final Root<TrainerEntity> root = cr.from(TrainerEntity.class);

        cr.select(root).where(cb.equal(root.get("userName"), userName));
        return entityManager.createQuery(cr).getResultList().stream()
            .findFirst()
            .map(EntityMapper::toDomain);
    }
}
