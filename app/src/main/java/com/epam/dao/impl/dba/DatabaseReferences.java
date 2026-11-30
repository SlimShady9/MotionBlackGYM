package com.epam.dao.impl.dba;

import com.epam.dao.entity.TrainingTypeEntity;
import com.epam.domain.TrainingType;
import com.epam.domain.exeception.EntityNotFoundException;

import jakarta.persistence.EntityManager;

final class DatabaseReferences {

    private DatabaseReferences() {}

    static TrainingTypeEntity trainingType(EntityManager manager, TrainingType type) {
        if (type == null) {
            throw new IllegalArgumentException("Training type must not be null");
        }
        var matches = manager.createQuery(
            "select t from TrainingTypeEntity t where t.name = :name", TrainingTypeEntity.class
        ).setParameter("name", type.name()).getResultList();
        if (matches.isEmpty()) {
            throw new EntityNotFoundException("TrainingType: " + type.name());
        }
        if (matches.size() != 1) {
            throw new IllegalStateException("Duplicate training type: " + type.name());
        }
        return matches.getFirst();
    }

    static <T> T require(EntityManager manager, Class<T> type, Integer id) {
        if (id == null) {
            throw new IllegalArgumentException("Entity ID must not be null");
        }
        var entity = manager.find(type, id);
        if (entity == null) {
            throw new EntityNotFoundException(type.getName());
        }
        return entity;
    }
}
