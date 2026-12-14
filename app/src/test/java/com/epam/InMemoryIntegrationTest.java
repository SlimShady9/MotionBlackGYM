package com.epam;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;
import org.springframework.test.context.ActiveProfiles;

import com.epam.facade.GymFacade;
import com.epam.dao.LoginAttemptDao;
import com.epam.dao.RevokedTokenDao;
import com.epam.dao.impl.mem.RevokedTokenDaoInMem;
import com.epam.domain.LoginAttempt;
import com.epam.domain.RevokedToken;
import com.epam.domain.exeception.AlreadyExistsException;
import com.epam.domain.exeception.EntityNotFoundException;
import com.epam.dto.request.CreateTraineeRequest;
import com.epam.security.AuthenticationAspect;
import com.epam.service.TraineeService;
import com.epam.service.LoginAttemptService;
import com.epam.service.RevokedTokenService;

@SpringBootTest(classes = App.class, properties = {
    "security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
    "security.actuator.username=actuator-test",
    "security.actuator.password=actuator-test-password"
})
@ActiveProfiles("local")
class InMemoryIntegrationTest {
    @Autowired
    private GymFacade facade;
    @Autowired
    private ApplicationContext context;
    @Autowired
    private LoginAttemptDao loginAttemptDao;
    @Autowired
    private RevokedTokenDao revokedTokenDao;
    @Autowired
    private TraineeService traineeService;

    @Test
    void applicationContextLoads() {
        assertNotNull(facade);
        assertNotNull(context.getBean(AuthenticationAspect.class));
        assertTrue(context.getBeansOfType(DataSource.class).isEmpty());
    }

    @Test
    void storesRevokedTokensAndRemovesOnlyExpiredEntries() {
        var cutoff = Instant.parse("2030-01-01T00:00:00Z");
        revokedTokenDao.save(new RevokedToken("memory-expired", cutoff.minusSeconds(1)));
        revokedTokenDao.save(new RevokedToken("memory-boundary", cutoff));
        revokedTokenDao.save(new RevokedToken("memory-active", cutoff.plusSeconds(1)));
        assertTrue(revokedTokenDao.contains("memory-active"));
        assertThrows(AlreadyExistsException.class,
            () -> revokedTokenDao.save(new RevokedToken("memory-active", cutoff.plusSeconds(1))));

        assertEquals(2, revokedTokenDao.deleteExpired(cutoff));
        assertTrue(!revokedTokenDao.contains("memory-expired"));
        assertTrue(!revokedTokenDao.contains("memory-boundary"));
        assertTrue(revokedTokenDao.contains("memory-active"));
    }

    @Test
    void cleansUpExpiredRevocationsAndRegistersScheduledTask() {
        var now = Instant.parse("2030-01-01T00:00:00Z");
        var dao = new RevokedTokenDaoInMem();
        dao.save(new RevokedToken("cleanup-expired", now.minusSeconds(1)));
        dao.save(new RevokedToken("cleanup-boundary", now));
        dao.save(new RevokedToken("cleanup-active", now.plusSeconds(1)));
        var service = new RevokedTokenService(dao, Clock.fixed(now, ZoneOffset.UTC));

        service.deleteExpiredTokens();

        assertTrue(!dao.contains("cleanup-expired"));
        assertTrue(!dao.contains("cleanup-boundary"));
        assertTrue(dao.contains("cleanup-active"));
        var scheduler = context.getBean(ScheduledAnnotationBeanPostProcessor.class);
        assertTrue(scheduler.getScheduledTasks().stream()
            .anyMatch(task -> task.getTask().toString()
                .equals(RevokedTokenService.class.getName() + ".deleteExpiredTokens")));
    }

    @Test
    void updatesLoginAttemptsAtomicallyForExistingUser() throws Exception {
        var id = traineeService.createTrainee(new CreateTraineeRequest("Lock", "Memory", null, null)).userId();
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
        traineeService.deleteTrainee(id);
        assertTrue(loginAttemptDao.findByUserId(id).isEmpty());
        assertThrows(EntityNotFoundException.class, () -> loginAttemptDao.update(id, current -> current));
    }

    @Test
    void locksForFifteenMinutesAndResetsAfterExpiryOrSuccess() {
        var id = traineeService.createTrainee(new CreateTraineeRequest("Lock", "Timing", null, null)).userId();
        var start = Instant.parse("2030-01-01T00:00:00Z");
        var expiration = start.plus(Duration.ofMinutes(15));
        var service = new LoginAttemptService(loginAttemptDao, Clock.fixed(start, ZoneOffset.UTC));

        service.recordFailedAttempt(id);
        service.recordFailedAttempt(id);
        assertTrue(!service.hasReachedMaxAttempts(id));
        assertTrue(service.recordSuccessfulAttempt(id));
        assertEquals(0, loginAttemptDao.findByUserId(id).orElseThrow().failedAttempts());

        service.recordFailedAttempt(id);
        service.recordFailedAttempt(id);
        service.recordFailedAttempt(id);
        assertTrue(service.hasReachedMaxAttempts(id));
        assertEquals(expiration, loginAttemptDao.findByUserId(id).orElseThrow().blockedUntil());
        assertTrue(!service.recordSuccessfulAttempt(id));
        service.recordFailedAttempt(id);
        assertEquals(expiration, loginAttemptDao.findByUserId(id).orElseThrow().blockedUntil());

        var beforeExpiry = new LoginAttemptService(
            loginAttemptDao, Clock.fixed(expiration.minusSeconds(1), ZoneOffset.UTC));
        assertTrue(beforeExpiry.hasReachedMaxAttempts(id));
        var atExpiry = new LoginAttemptService(
            loginAttemptDao, Clock.fixed(expiration, ZoneOffset.UTC));
        assertTrue(!atExpiry.hasReachedMaxAttempts(id));
        atExpiry.recordFailedAttempt(id);
        var state = loginAttemptDao.findByUserId(id).orElseThrow();
        assertEquals(1, state.failedAttempts());
        assertEquals(null, state.blockedUntil());
        assertTrue(atExpiry.recordSuccessfulAttempt(id));
        assertEquals(0, loginAttemptDao.findByUserId(id).orElseThrow().failedAttempts());
    }
}
