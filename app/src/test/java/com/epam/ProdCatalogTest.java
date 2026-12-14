package com.epam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.jdbc.datasource.init.ScriptException;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(classes = App.class, properties = {
    "db.url=jdbc:h2:mem:prod_catalog",
    "db.username=sa",
    "db.password=",
    "security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
    "security.actuator.username=actuator-test",
    "security.actuator.password=actuator-test-password"
})
@ActiveProfiles("prod")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ProdCatalogTest {
    @Autowired
    private DataSource dataSource;

    @AfterEach
    void restoreCatalog() {
        new JdbcTemplate(dataSource).update("delete from TrainingTypeEntity");
        loadCatalog();
    }

    @Test
    @Order(1)
    void initializesCatalogOnStartup() {
        var jdbc = new JdbcTemplate(dataSource);
        assertEquals(List.of("WEIGHTS", "AREOBICS", "YOGA"), jdbc.queryForList(
            "select name from TrainingTypeEntity order by trainingid", String.class
        ));
    }

    @Test
    void addsOnlyMissingTypesAndCanRunMoreThanOnce() {
        var jdbc = new JdbcTemplate(dataSource);
        jdbc.update("delete from TrainingTypeEntity");
        jdbc.update("insert into TrainingTypeEntity (trainingid, name) values (40, 'YOGA'), (100, 'OTHER')");

        loadCatalog();
        loadCatalog();

        var entries = jdbc.query("select name, trainingid from TrainingTypeEntity",
            (rs, row) -> Map.entry(rs.getString(1), rs.getInt(2)));
        assertEquals(Map.of("WEIGHTS", 1, "AREOBICS", 2, "YOGA", 40, "OTHER", 100),
            entries.stream().collect(java.util.stream.Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
    }

    @Test
    void rejectsConflictingIdsWithoutChangingExistingTypes() {
        var jdbc = new JdbcTemplate(dataSource);
        jdbc.update("delete from TrainingTypeEntity");
        jdbc.update("insert into TrainingTypeEntity (trainingid, name) values (1, 'OTHER')");

        assertThrows(ScriptException.class, this::loadCatalog);

        assertEquals(List.of("OTHER"), jdbc.queryForList("select name from TrainingTypeEntity", String.class));
    }

    private void loadCatalog() {
        new ResourceDatabasePopulator(new ClassPathResource("db/training-type-data.sql")).execute(dataSource);
    }
}
