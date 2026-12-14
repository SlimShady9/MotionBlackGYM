package com.epam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.List;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.context.WebApplicationContext;

import com.epam.config.DbaConfig;
import com.epam.dao.TrainingTypeDao;
import com.epam.dao.TrainingDao;
import com.epam.dao.LoginAttemptDao;
import com.epam.dao.RevokedTokenDao;
import com.epam.dao.entity.LoginAttemptEntity;
import com.epam.dao.entity.RevokedTokenEntity;
import com.epam.dao.entity.TraineeEntity;
import com.epam.domain.TrainingType;
import com.epam.domain.LoginAttempt;
import com.epam.domain.RevokedToken;
import com.epam.domain.exeception.AlreadyExistsException;
import com.epam.domain.exeception.EntityNotFoundException;
import com.epam.dto.request.CreateTraineeRequest;
import com.epam.security.AuthenticationAspect;
import com.epam.security.jwt.JwtService;
import com.epam.service.TraineeService;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.servlet.Filter;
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
    private WebApplicationContext webContext;
    @Autowired
    private TrainingDao trainingDao;
    @Autowired
    private MeterRegistry registry;

    @Autowired
    private LoginAttemptDao loginAttemptDao;

    @Autowired
    private RevokedTokenDao revokedTokenDao;

    @Autowired
    private TraineeService traineeService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    @Qualifier("apiAuthenticationManager")
    private AuthenticationManager authenticationManager;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void logoutRevokesTokenInDatabase() throws Exception {
        var user = traineeService.createTrainee(new CreateTraineeRequest("Logout", "Database", null, null));
        var jwtService = context.getBean(JwtService.class);
        var token = jwtService.createToken(user.userId().toString(), Instant.now().plusSeconds(120));
        var tokenId = jwtService.verify(token).orElseThrow().tokenId();
        try {
            var mvc = MockMvcBuilders.webAppContextSetup(webContext)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
            var authorization = "Bearer " + token;

            assertEquals(204, mvc.perform(post("/api/logout").header("Authorization", authorization))
                .andReturn().getResponse().getStatus());
            assertTrue(revokedTokenDao.contains(tokenId));
            assertEquals(401, mvc.perform(get("/api/training-types").header("Authorization", authorization))
                .andReturn().getResponse().getStatus());
        } finally {
            new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
                var revoked = entityManager.find(RevokedTokenEntity.class, tokenId);
                if (revoked != null) {
                    entityManager.remove(revoked);
                }
            });
            traineeService.deleteTrainee(user.userId());
        }
    }

    @Test
    @Transactional
    void storesRevokedTokensAndRemovesOnlyExpiredEntries() {
        var cutoff = Instant.parse("2030-01-01T00:00:00Z");
        revokedTokenDao.save(new RevokedToken("db-expired", cutoff.minusSeconds(1)));
        revokedTokenDao.save(new RevokedToken("db-boundary", cutoff));
        revokedTokenDao.save(new RevokedToken("db-active", cutoff.plusSeconds(1)));
        assertTrue(revokedTokenDao.contains("db-active"));
        assertThrows(AlreadyExistsException.class,
            () -> revokedTokenDao.save(new RevokedToken("db-active", cutoff.plusSeconds(1))));

        assertEquals(2, revokedTokenDao.deleteExpired(cutoff));
        assertTrue(!revokedTokenDao.contains("db-expired"));
        assertTrue(!revokedTokenDao.contains("db-boundary"));
        assertTrue(revokedTokenDao.contains("db-active"));
    }

    @Test
    @Transactional
    void persistsLoginAttemptsAndRemovesThemWithTheUser() {
        var user = new TraineeEntity();
        user.setFirstName("Attempt");
        user.setLastName("Test");
        user.setUserName("attempt.test");
        user.setPassword("test-hash");
        user.setIsActive(true);
        entityManager.persist(user);

        var blockedUntil = Instant.parse("2030-01-01T00:05:00Z");
        var attempt = new LoginAttemptEntity();
        attempt.setUser(user);
        attempt.setFailedAttempts(3);
        attempt.setBlockedUntil(blockedUntil);
        entityManager.persist(attempt);
        entityManager.flush();
        var id = user.getUserId();
        entityManager.clear();

        var saved = entityManager.find(LoginAttemptEntity.class, id);
        assertEquals(3, saved.getFailedAttempts());
        assertEquals(blockedUntil, saved.getBlockedUntil());
        assertEquals(id, saved.getUser().getUserId());

        entityManager.remove(entityManager.find(TraineeEntity.class, id));
        entityManager.flush();
        entityManager.clear();
        assertNull(entityManager.find(LoginAttemptEntity.class, id));
    }

    @Test
    void serializesConcurrentLoginAttemptUpdates() throws Exception {
        var user = traineeService.createTrainee(new CreateTraineeRequest("Lock", "Database", null, null));
        var id = user.userId();
        try {
            assertTrue(loginAttemptDao.findByUserId(id).isEmpty());
            try (var executor = Executors.newFixedThreadPool(4)) {
                var tasks = IntStream.range(0, 12).mapToObj(index -> executor.submit(() ->
                    loginAttemptDao.update(id,
                        current -> new LoginAttempt(id, current.failedAttempts() + 1, null)))).toList();
                for (var task : tasks) {
                    task.get();
                }
            }
            assertEquals(12, loginAttemptDao.findByUserId(id).orElseThrow().failedAttempts());
            assertThrows(IllegalArgumentException.class, () -> loginAttemptDao.update(id,
                current -> new LoginAttempt(id + 1, 0, null)));
            assertEquals(12, loginAttemptDao.findByUserId(id).orElseThrow().failedAttempts());
        } finally {
            traineeService.deleteTrainee(id);
        }
        assertTrue(loginAttemptDao.findByUserId(id).isEmpty());
        assertThrows(EntityNotFoundException.class, () -> loginAttemptDao.update(id, current -> current));
    }

    @Test
    void failedLoginIsCommittedEvenWhenOuterTransactionRollsBack() {
        var user = traineeService.createTrainee(new CreateTraineeRequest("Lock", "Commit", null, null));
        try {
            new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
                assertThrows(BadCredentialsException.class, () -> authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(user.userName(), "wrong")));
                status.setRollbackOnly();
            });
            assertEquals(1, loginAttemptDao.findByUserId(user.userId()).orElseThrow().failedAttempts());
            for (int attempt = 0; attempt < 2; attempt++) {
                assertThrows(BadCredentialsException.class, () -> authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(user.userName(), "wrong")));
            }
            assertThrows(BadCredentialsException.class, () -> authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(user.userName(), user.password())));
            var state = loginAttemptDao.findByUserId(user.userId()).orElseThrow();
            assertEquals(3, state.failedAttempts());
            assertTrue(state.blockedUntil().isAfter(Instant.now()));
        } finally {
            traineeService.deleteTrainee(user.userId());
        }
    }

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
