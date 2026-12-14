package com.epam;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import com.epam.facade.GymFacade;
import com.epam.security.AuthenticationAspect;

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

    @Test
    void applicationContextLoads() {
        assertNotNull(facade);
        assertNotNull(context.getBean(AuthenticationAspect.class));
        assertTrue(context.getBeansOfType(DataSource.class).isEmpty());
    }
}
