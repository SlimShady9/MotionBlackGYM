package com.epam.dao.impl.dba;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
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
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.epam.dao.entity.TraineeEntity;
import com.epam.dao.entity.TrainerEntity;
import com.epam.domain.Trainee;
import com.epam.domain.Trainer;
import com.epam.domain.exeception.EntityNotFoundException;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

class TraineeDbDaoTest {
    private final EntityManager manager = mock(EntityManager.class);
    private final TraineeDbDao dao = new TraineeDbDao();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(dao, "entityManager", manager);
    }

    @Test
    void retrievesAndMapsExistingTrainees() {
        var entity = new TraineeEntity();
        entity.setUserId(7);
        entity.setFirstName("Ada");
        entity.setAddress("Gym");
        when(manager.find(TraineeEntity.class, 7)).thenReturn(entity);

        var trainee = dao.get(7).orElseThrow();

        assertEquals(7, trainee.getUserId());
        assertEquals("Ada", trainee.getFirstName());
        assertEquals("Gym", trainee.getAddress());
        assertTrue(dao.get(8).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> dao.get(null));
    }

    @Test
    void listsAndMapsTrainees() {
        @SuppressWarnings("unchecked")
        var query = (TypedQuery<TraineeEntity>) mock(TypedQuery.class);
        var entity = new TraineeEntity();
        entity.setUserId(7);
        when(manager.createQuery("select t from TraineeEntity t", TraineeEntity.class)).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(entity));

        assertEquals(7, dao.getAll().getFirst().getUserId());
    }

    @Test
    void savesMappedTraineeAndPropagatesGeneratedId() {
        var trainee = new Trainee();
        trainee.setFirstName("Ada");
        trainee.setAddress("Gym");
        doAnswer(invocation -> {
            TraineeEntity entity = invocation.getArgument(0);
            assertEquals("Ada", entity.getFirstName());
            assertEquals("Gym", entity.getAddress());
            entity.setUserId(7);
            return null;
        }).when(manager).persist(any(TraineeEntity.class));

        dao.save(trainee);

        assertEquals(7, trainee.getUserId());
        assertThrows(IllegalArgumentException.class, () -> dao.save(trainee));
    }

    @Test
    void updatesManagedEntityAndRejectsMissingEntity() {
        var trainee = new Trainee();
        trainee.setUserId(7);
        trainee.setFirstName("Updated");
        trainee.setAddress("New gym");
        var entity = new TraineeEntity();
        when(manager.find(TraineeEntity.class, 7)).thenReturn(entity);

        dao.update(trainee);
        assertEquals("Updated", entity.getFirstName());
        assertEquals("New gym", entity.getAddress());

        trainee.setUserId(8);
        assertThrows(EntityNotFoundException.class, () -> dao.update(trainee));
    }

    @Test
    void replacesAssignmentsOnlyAfterResolvingAllTrainers() {
        var trainee = new TraineeEntity();
        var oldTrainer = new TrainerEntity();
        oldTrainer.setUserId(2);
        trainee.getTrainers().add(oldTrainer);
        var newTrainer = new TrainerEntity();
        newTrainer.setUserId(3);
        var trainer = new Trainer();
        trainer.setUserId(3);
        when(manager.find(TraineeEntity.class, 1)).thenReturn(trainee);
        when(manager.find(TrainerEntity.class, 3)).thenReturn(newTrainer);

        dao.replaceAssignedTrainers(1, List.of(trainer));
        assertEquals(Set.of(3), dao.getAssignedTrainerIds(1));
        assertSame(newTrainer, trainee.getTrainers().iterator().next());

        trainer.setUserId(4);
        assertThrows(EntityNotFoundException.class, () -> dao.replaceAssignedTrainers(1, List.of(trainer)));
        assertEquals(Set.of(newTrainer), trainee.getTrainers());
    }

    @Test
    void flushesBeforeRemovingManagedTrainee() {
        var trainee = new Trainee();
        trainee.setUserId(7);
        var entity = new TraineeEntity();
        when(manager.find(TraineeEntity.class, 7)).thenReturn(entity);

        dao.delete(trainee);

        var order = inOrder(manager);
        order.verify(manager).flush();
        order.verify(manager).find(TraineeEntity.class, 7);
        order.verify(manager).remove(entity);
    }

    @Test
    void rejectsBlankUsernamesWithoutQueryingDatabase() {
        assertThrows(IllegalArgumentException.class, () -> dao.findByUsername(null));
        assertThrows(IllegalArgumentException.class, () -> dao.findByUsername(" "));
        verify(manager, never()).getCriteriaBuilder();
        assertFalse(dao.get(123).isPresent());
    }

    @Test
    void findsTraineeByExactUsername() {
        var builder = mock(CriteriaBuilder.class);
        @SuppressWarnings("unchecked")
        var criteria = (CriteriaQuery<TraineeEntity>) mock(CriteriaQuery.class);
        @SuppressWarnings("unchecked")
        var root = (Root<TraineeEntity>) mock(Root.class);
        @SuppressWarnings("unchecked")
        var username = (Path<Object>) mock(Path.class);
        var predicate = mock(Predicate.class);
        @SuppressWarnings("unchecked")
        var query = (TypedQuery<TraineeEntity>) mock(TypedQuery.class);
        var entity = new TraineeEntity();
        entity.setUserId(7);
        entity.setUserName("ada");
        when(manager.getCriteriaBuilder()).thenReturn(builder);
        when(builder.createQuery(TraineeEntity.class)).thenReturn(criteria);
        when(criteria.from(TraineeEntity.class)).thenReturn(root);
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
}
