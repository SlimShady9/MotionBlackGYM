package com.epam.dao.impl.dba;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.epam.dao.entity.TrainerEntity;
import com.epam.dao.entity.TrainingTypeEntity;
import com.epam.domain.Trainer;
import com.epam.domain.TrainingType;
import com.epam.domain.exeception.EntityNotFoundException;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

class TrainerDbDaoTest {
    private final EntityManager manager = mock(EntityManager.class);
    private final TrainerDbDao dao = new TrainerDbDao();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(dao, "entityManager", manager);
    }

    @Test
    void retrievesAndMapsTrainerAndSpecialization() {
        var type = type("YOGA");
        var entity = new TrainerEntity();
        entity.setUserId(7);
        entity.setFirstName("Ada");
        entity.setSpecialization(type);
        when(manager.find(TrainerEntity.class, 7)).thenReturn(entity);

        var trainer = dao.get(7).orElseThrow();

        assertEquals(7, trainer.getUserId());
        assertEquals("Ada", trainer.getFirstName());
        assertEquals(TrainingType.YOGA, trainer.getSpecialization());
        assertTrue(dao.get(8).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> dao.get(null));
    }

    @Test
    void listsAndMapsTrainers() {
        @SuppressWarnings("unchecked")
        var query = (TypedQuery<TrainerEntity>) mock(TypedQuery.class);
        var entity = new TrainerEntity();
        entity.setUserId(7);
        entity.setSpecialization(type("YOGA"));
        when(manager.createQuery("select t from TrainerEntity t", TrainerEntity.class)).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(entity));

        assertEquals(TrainingType.YOGA, dao.getAll().getFirst().getSpecialization());
    }

    @Test
    void savesTrainerWithResolvedSpecializationAndGeneratedId() {
        var specialization = type("YOGA");
        stubTypes(List.of(specialization));
        var trainer = new Trainer();
        trainer.setFirstName("Ada");
        trainer.setSpecialization(TrainingType.YOGA);
        doAnswer(invocation -> {
            TrainerEntity entity = invocation.getArgument(0);
            assertEquals("Ada", entity.getFirstName());
            assertEquals(specialization, entity.getSpecialization());
            entity.setUserId(7);
            return null;
        }).when(manager).persist(any(TrainerEntity.class));

        dao.save(trainer);

        assertEquals(7, trainer.getUserId());
        assertThrows(IllegalArgumentException.class, () -> dao.save(trainer));
    }

    @Test
    void updatesSpecializationAndDoesNotMutateWhenTypeIsMissing() {
        var trainer = new Trainer();
        trainer.setUserId(7);
        trainer.setFirstName("Updated");
        trainer.setSpecialization(TrainingType.YOGA);
        var entity = new TrainerEntity();
        entity.setFirstName("Original");
        when(manager.find(TrainerEntity.class, 7)).thenReturn(entity);
        var query = stubTypes(List.of());

        assertThrows(EntityNotFoundException.class, () -> dao.update(trainer));
        assertEquals("Original", entity.getFirstName());

        var specialization = type("YOGA");
        when(query.getResultList()).thenReturn(List.of(specialization));
        dao.update(trainer);
        assertEquals("Updated", entity.getFirstName());
        assertEquals(specialization, entity.getSpecialization());
    }

    @Test
    void rejectsAmbiguousOrNullSpecializationBeforePersisting() {
        var trainer = new Trainer();
        trainer.setSpecialization(TrainingType.YOGA);
        stubTypes(List.of(type("YOGA"), type("YOGA")));
        assertThrows(IllegalStateException.class, () -> dao.save(trainer));
        trainer.setSpecialization(null);
        assertThrows(IllegalArgumentException.class, () -> dao.save(trainer));
        verify(manager, never()).persist(any());
    }

    @Test
    void flushesBeforeRemovingManagedTrainer() {
        var trainer = new Trainer();
        trainer.setUserId(7);
        var entity = new TrainerEntity();
        when(manager.find(TrainerEntity.class, 7)).thenReturn(entity);

        dao.delete(trainer);

        var order = inOrder(manager);
        order.verify(manager).flush();
        order.verify(manager).find(TrainerEntity.class, 7);
        order.verify(manager).remove(entity);
    }

    @Test
    void rejectsBlankUsernamesWithoutQueryingDatabase() {
        assertThrows(IllegalArgumentException.class, () -> dao.findByUsername(null));
        assertThrows(IllegalArgumentException.class, () -> dao.findByUsername(" "));
        verify(manager, never()).getCriteriaBuilder();
    }

    @Test
    void findsTrainerByExactUsername() {
        var builder = mock(CriteriaBuilder.class);
        @SuppressWarnings("unchecked")
        var criteria = (CriteriaQuery<TrainerEntity>) mock(CriteriaQuery.class);
        @SuppressWarnings("unchecked")
        var root = (Root<TrainerEntity>) mock(Root.class);
        @SuppressWarnings("unchecked")
        var username = (Path<Object>) mock(Path.class);
        var predicate = mock(Predicate.class);
        @SuppressWarnings("unchecked")
        var query = (TypedQuery<TrainerEntity>) mock(TypedQuery.class);
        var entity = new TrainerEntity();
        entity.setUserId(7);
        entity.setSpecialization(type("YOGA"));
        when(manager.getCriteriaBuilder()).thenReturn(builder);
        when(builder.createQuery(TrainerEntity.class)).thenReturn(criteria);
        when(criteria.from(TrainerEntity.class)).thenReturn(root);
        when(root.get("userName")).thenReturn(username);
        when(builder.equal(username, "ada")).thenReturn(predicate);
        when(criteria.select(root)).thenReturn(criteria);
        when(manager.createQuery(criteria)).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(entity));

        assertEquals(7, dao.findByUsername("ada").orElseThrow().getUserId());

        verify(criteria).where(predicate);
        when(query.getResultList()).thenReturn(List.of());
        assertTrue(dao.findByUsername("ada").isEmpty());
    }

    private TypedQuery<TrainingTypeEntity> stubTypes(List<TrainingTypeEntity> types) {
        @SuppressWarnings("unchecked")
        var query = (TypedQuery<TrainingTypeEntity>) mock(TypedQuery.class);
        when(manager.createQuery(
            "select t from TrainingTypeEntity t where t.name = :name", TrainingTypeEntity.class
        )).thenReturn(query);
        when(query.setParameter("name", "YOGA")).thenReturn(query);
        when(query.getResultList()).thenReturn(types);
        return query;
    }

    private static TrainingTypeEntity type(String name) {
        var type = new TrainingTypeEntity();
        type.setName(name);
        return type;
    }
}
