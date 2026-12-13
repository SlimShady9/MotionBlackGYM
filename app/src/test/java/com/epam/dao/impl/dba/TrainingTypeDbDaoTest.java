package com.epam.dao.impl.dba;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.epam.dao.TrainingTypeDao;
import com.epam.dao.entity.TrainingTypeEntity;
import com.epam.domain.TrainingType;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

class TrainingTypeDbDaoTest {
    @Test
    void mapsTrainingTypesInDatabaseOrder() {
        var manager = mock(EntityManager.class);
        @SuppressWarnings("unchecked")
        var query = (TypedQuery<TrainingTypeEntity>) mock(TypedQuery.class);
        var yoga = new TrainingTypeEntity();
        yoga.setTrainingId(1);
        yoga.setName("YOGA");
        var weights = new TrainingTypeEntity();
        weights.setTrainingId(2);
        weights.setName("WEIGHTS");
        when(manager.createQuery(
            "select t from TrainingTypeEntity t order by t.trainingId", TrainingTypeEntity.class
        )).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(yoga, weights));
        var dao = new TrainingTypeDbDao();
        ReflectionTestUtils.setField(dao, "entityManager", manager);

        assertEquals(List.of(
            new TrainingTypeDao.Entry(1, TrainingType.YOGA),
            new TrainingTypeDao.Entry(2, TrainingType.WEIGHTS)
        ), dao.getAll());
    }
}
