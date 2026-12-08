package com.epam.dao.impl.dba;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import com.epam.dao.entity.TraineeEntity;
import com.epam.dao.entity.TrainerEntity;
import com.epam.dao.entity.TrainingEntity;
import com.epam.dao.entity.TrainingTypeEntity;
import com.epam.domain.Trainee;
import com.epam.domain.Trainer;
import com.epam.domain.Training;
import com.epam.domain.TrainingType;
import com.epam.domain.exeception.EntityNotFoundException;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

class TrainingDbDaoTest {
    private final EntityManager manager = mock(EntityManager.class);
    private final TrainingDbDao dao = new TrainingDbDao();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(dao, "entityManager", manager);
    }

    @Test
    void retrievesAndMapsTrainingRelationships() {
        var type = type();
        var first = traineeEntity(1);
        var second = traineeEntity(2);
        var trainer = trainerEntity(type);
        var entity = new TrainingEntity();
        entity.setTrainingId(9);
        entity.setTrainees(List.of(second, first));
        entity.setTrainer(trainer);
        entity.setTrainingType(type);
        entity.setTrainingName("Group");
        entity.setTrainingDate(new Date(0));
        entity.setTrainingDuration(900000L);
        when(manager.find(TrainingEntity.class, 9)).thenReturn(entity);

        var training = dao.get(9).orElseThrow();

        assertEquals(List.of(2, 1), training.getTrainees().stream().map(Trainee::getUserId).toList());
        assertEquals(3, training.getTrainer().getUserId());
        assertEquals(TrainingType.YOGA, training.getTrainingType());
        assertEquals("Group", training.getTrainingName());
        assertTrue(dao.get(10).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> dao.get(null));
    }

    @Test
    void listsAndMapsTrainings() {
        @SuppressWarnings("unchecked")
        var query = (TypedQuery<TrainingEntity>) mock(TypedQuery.class);
        var type = type();
        var entity = new TrainingEntity();
        entity.setTrainingId(9);
        entity.setTrainees(List.of(traineeEntity(1)));
        entity.setTrainer(trainerEntity(type));
        entity.setTrainingType(type);
        when(manager.createQuery("select t from TrainingEntity t", TrainingEntity.class)).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(entity));

        assertEquals(9, dao.getAll().getFirst().getTrainingId());
    }

    @Test
    void savesTrainingWithResolvedReferencesAndGeneratedId() {
        var training = training();
        var first = traineeEntity(1);
        var second = traineeEntity(2);
        var type = type();
        var trainer = trainerEntity(type);
        when(manager.find(TraineeEntity.class, 1)).thenReturn(first);
        when(manager.find(TraineeEntity.class, 2)).thenReturn(second);
        when(manager.find(TrainerEntity.class, 3)).thenReturn(trainer);
        stubType(List.of(type));
        doAnswer(invocation -> {
            TrainingEntity entity = invocation.getArgument(0);
            assertEquals(List.of(first, second), entity.getTrainees());
            assertSame(trainer, entity.getTrainer());
            assertSame(type, entity.getTrainingType());
            assertEquals("Group", entity.getTrainingName());
            entity.setTrainingId(9);
            return null;
        }).when(manager).persist(any(TrainingEntity.class));

        dao.save(training);

        assertEquals(9, training.getTrainingId());
        assertThrows(IllegalArgumentException.class, () -> dao.save(training));
    }

    @Test
    void rejectsInvalidParticipantsBeforePersisting() {
        var training = training();
        training.setTrainees(List.of());
        assertThrows(IllegalArgumentException.class, () -> dao.save(training));
        training.setTrainees(List.of(trainee(1), trainee(1)));
        assertThrows(IllegalArgumentException.class, () -> dao.save(training));
        training.setTrainees(List.of(trainee(1)));
        training.setTrainer(null);
        assertThrows(IllegalArgumentException.class, () -> dao.save(training));
        verify(manager, never()).persist(any());
    }

    @Test
    void missingParticipantPreventsSaving() {
        var training = training();
        when(manager.find(TraineeEntity.class, 1)).thenReturn(traineeEntity(1));

        assertThrows(EntityNotFoundException.class, () -> dao.save(training));

        verify(manager, never()).persist(any());
    }

    @Test
    void updateDoesNotMutateManagedTrainingWhenTypeIsMissing() {
        var training = training();
        training.setTrainingId(9);
        var entity = new TrainingEntity();
        entity.setTrainingName("Original");
        var type = type();
        when(manager.find(TrainingEntity.class, 9)).thenReturn(entity);
        when(manager.find(TraineeEntity.class, 1)).thenReturn(traineeEntity(1));
        when(manager.find(TraineeEntity.class, 2)).thenReturn(traineeEntity(2));
        when(manager.find(TrainerEntity.class, 3)).thenReturn(trainerEntity(type));
        var query = stubType(List.of());

        assertThrows(EntityNotFoundException.class, () -> dao.update(training));
        assertEquals("Original", entity.getTrainingName());

        when(query.getResultList()).thenReturn(List.of(type));
        dao.update(training);
        assertEquals("Group", entity.getTrainingName());
        assertSame(type, entity.getTrainingType());
    }

    @Test
    void removesManagedTrainingAndRejectsMissingOne() {
        var training = training();
        training.setTrainingId(9);
        var entity = new TrainingEntity();
        when(manager.find(TrainingEntity.class, 9)).thenReturn(entity);

        dao.delete(training);
        verify(manager).remove(entity);

        training.setTrainingId(10);
        assertThrows(EntityNotFoundException.class, () -> dao.delete(training));
    }

    @Test
    void appliesTraineeDateNameAndTypeFilters() {
        var fixture = criteriaFixture();
        var from = new Date(1000);
        var to = new Date(2000);

        assertTrue(dao.findForTrainee(1, from, to, "CoAch", TrainingType.YOGA).isEmpty());

        verify(fixture.builder()).equal(fixture.root().join("trainees").get("userId"), 1);
        verify(fixture.builder()).greaterThanOrEqualTo(fixture.root().get("trainingDate"), from);
        verify(fixture.builder()).lessThanOrEqualTo(fixture.root().get("trainingDate"), to);
        verify(fixture.builder()).locate(
            fixture.builder().lower(fixture.root().get("trainer").get("firstName")), "coach");
        verify(fixture.builder()).locate(
            fixture.builder().lower(fixture.root().get("trainer").get("lastName")), "coach");
        verify(fixture.builder()).equal(fixture.root().get("trainingType").get("name"), "YOGA");
        verify(fixture.query()).distinct(true);
        var predicates = ArgumentCaptor.forClass(Predicate[].class);
        verify(fixture.query()).where(predicates.capture());
        var values = predicates.getValue();
        assertEquals(5, values.length);
        assertSame(fixture.builder().equal(fixture.root().join("trainees").get("userId"), 1), values[0]);
        assertSame(fixture.builder().greaterThanOrEqualTo(fixture.root().get("trainingDate"), from), values[1]);
        assertSame(fixture.builder().lessThanOrEqualTo(fixture.root().get("trainingDate"), to), values[2]);
        var trainer = fixture.root().get("trainer");
        var firstName = fixture.builder().locate(fixture.builder().lower(trainer.get("firstName")), "coach");
        var lastName = fixture.builder().locate(fixture.builder().lower(trainer.get("lastName")), "coach");
        assertSame(fixture.builder().or(
            fixture.builder().greaterThan(firstName, 0), fixture.builder().greaterThan(lastName, 0)
        ), values[3]);
        assertSame(fixture.builder().equal(fixture.root().get("trainingType").get("name"), "YOGA"), values[4]);
    }

    @Test
    void appliesTrainerAndTraineeNameFilters() {
        var fixture = criteriaFixture();

        assertTrue(dao.findForTrainer(3, null, null, "AlIce").isEmpty());

        verify(fixture.builder()).equal(fixture.root().get("trainer").get("userId"), 3);
        verify(fixture.builder()).locate(
            fixture.builder().lower(fixture.root().join("trainees").get("firstName")), "alice");
        verify(fixture.builder()).locate(
            fixture.builder().lower(fixture.root().join("trainees").get("lastName")), "alice");
        verify(fixture.query()).distinct(true);
        var predicates = ArgumentCaptor.forClass(Predicate[].class);
        verify(fixture.query()).where(predicates.capture());
        assertEquals(2, predicates.getValue().length);
        assertSame(fixture.builder().equal(fixture.root().get("trainer").get("userId"), 3),
            predicates.getValue()[0]);
        var trainee = fixture.root().join("trainees");
        var firstName = fixture.builder().locate(fixture.builder().lower(trainee.get("firstName")), "alice");
        var lastName = fixture.builder().locate(fixture.builder().lower(trainee.get("lastName")), "alice");
        assertSame(fixture.builder().or(
            fixture.builder().greaterThan(firstName, 0), fixture.builder().greaterThan(lastName, 0)
        ), predicates.getValue()[1]);
    }

    private CriteriaFixture criteriaFixture() {
        var builder = mock(CriteriaBuilder.class, RETURNS_DEEP_STUBS);
        @SuppressWarnings("unchecked")
        var criteria = (CriteriaQuery<TrainingEntity>) mock(CriteriaQuery.class);
        @SuppressWarnings("unchecked")
        var root = (Root<TrainingEntity>) mock(Root.class, RETURNS_DEEP_STUBS);
        @SuppressWarnings("unchecked")
        var query = (TypedQuery<TrainingEntity>) mock(TypedQuery.class);
        when(manager.getCriteriaBuilder()).thenReturn(builder);
        when(builder.createQuery(TrainingEntity.class)).thenReturn(criteria);
        when(criteria.from(TrainingEntity.class)).thenReturn(root);
        when(criteria.select(root)).thenReturn(criteria);
        when(criteria.distinct(true)).thenReturn(criteria);
        when(manager.createQuery(criteria)).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of());
        return new CriteriaFixture(builder, criteria, root);
    }

    private record CriteriaFixture(
        CriteriaBuilder builder, CriteriaQuery<TrainingEntity> query, Root<TrainingEntity> root
    ) {
    }

    private TypedQuery<TrainingTypeEntity> stubType(List<TrainingTypeEntity> types) {
        @SuppressWarnings("unchecked")
        var query = (TypedQuery<TrainingTypeEntity>) mock(TypedQuery.class);
        when(manager.createQuery(
            "select t from TrainingTypeEntity t where t.name = :name", TrainingTypeEntity.class
        )).thenReturn(query);
        when(query.setParameter("name", "YOGA")).thenReturn(query);
        when(query.getResultList()).thenReturn(types);
        return query;
    }

    private static Training training() {
        var trainer = new Trainer();
        trainer.setUserId(3);
        var training = new Training();
        training.setTrainees(List.of(trainee(1), trainee(2)));
        training.setTrainer(trainer);
        training.setTrainingType(TrainingType.YOGA);
        training.setTrainingName("Group");
        training.setDate(new Date(0));
        training.setTrainingDuration(900000L);
        return training;
    }

    private static Trainee trainee(int id) {
        var trainee = new Trainee();
        trainee.setUserId(id);
        return trainee;
    }

    private static TraineeEntity traineeEntity(int id) {
        var trainee = new TraineeEntity();
        trainee.setUserId(id);
        return trainee;
    }

    private static TrainerEntity trainerEntity(TrainingTypeEntity type) {
        var trainer = new TrainerEntity();
        trainer.setUserId(3);
        trainer.setSpecialization(type);
        return trainer;
    }

    private static TrainingTypeEntity type() {
        var type = new TrainingTypeEntity();
        type.setName("YOGA");
        return type;
    }
}
