package com.epam.dao.impl.dba;

import java.util.List;

import org.springframework.transaction.annotation.Transactional;

import com.epam.dao.TrainingTypeDao;
import com.epam.dao.entity.TrainingTypeEntity;
import com.epam.domain.TrainingType;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

public class TrainingTypeDbDao implements TrainingTypeDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional(readOnly = true)
    public List<Entry> getAll() {
        return entityManager.createQuery("select t from TrainingTypeEntity t order by t.trainingId", TrainingTypeEntity.class)
            .getResultList().stream()
            .map(type -> new Entry(type.getTrainingId(), TrainingType.valueOf(type.getName()))).toList();
    }
}
