package com.epam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.mock.env.MockEnvironment;

import com.epam.config.DbaConfig;
import com.epam.dao.TrainingTypeDao;
import com.epam.dao.TrainingDao;
import com.epam.domain.TrainingType;
import com.epam.security.AuthenticationAspect;

import io.micrometer.core.instrument.MeterRegistry;
@SpringBootTest(classes = App.class, properties = {
    "security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
    "security.actuator.username=actuator-test",
    "security.actuator.password=actuator-test-password"
})
@ActiveProfiles("dev")
class DevProfileTest {
    @Autowired
    private TrainingTypeDao trainingTypeDao;
    @Autowired
    private ApplicationContext context;
    @Autowired
    private TrainingDao trainingDao;
    @Autowired
    private MeterRegistry registry;

    @Test
    void recordsDatabaseDaoOperations() {
        trainingDao.getAll();
        assertThrows(IllegalArgumentException.class, () -> trainingDao.get(null));

        assertTrue(registry.get("gym.operations").tags("layer", "dao", "component", "TrainingDbDao",
            "operation", "getAll", "result", "success").counter().count() >= 1);
        assertTrue(registry.get("gym.operations").tags("layer", "dao", "component", "TrainingDbDao",
            "operation", "get", "result", "failure").counter().count() >= 1);
    }

    @Test
    void doesNotLoadAuthenticationAspect() {
        assertTrue(context.getBeansOfType(AuthenticationAspect.class).isEmpty());
    }

    @Test
    void loadsInitialTrainingTypesIntoH2() {
        assertEquals(List.of(
            new TrainingTypeDao.Entry(1, TrainingType.WEIGHTS),
            new TrainingTypeDao.Entry(2, TrainingType.AREOBICS),
            new TrainingTypeDao.Entry(3, TrainingType.YOGA)
        ), trainingTypeDao.getAll());
    }

    @Test
    void refusesNonMemoryDatabaseForDevBeforeConnecting() {
        var environment = new MockEnvironment();
        environment.setActiveProfiles("dev");
        assertThrows(IllegalStateException.class, () -> new DbaConfig().dataSource(
            10, "jdbc:postgresql://localhost:5432/motionblackgym", "user", "password", environment
        ));
    }
}
