package com.epam.config;

import java.util.Map;

import javax.sql.DataSource;

import org.hibernate.cfg.JdbcSettings;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import com.epam.dao.TraineeDao;
import com.epam.dao.LoginAttemptDao;
import com.epam.dao.RevokedTokenDao;
import com.epam.dao.TrainerDao;
import com.epam.dao.TrainingDao;
import com.epam.dao.TrainingTypeDao;
import com.epam.dao.impl.dba.TraineeDbDao;
import com.epam.dao.impl.dba.LoginAttemptDbDao;
import com.epam.dao.impl.dba.RevokedTokenDbDao;
import com.epam.dao.impl.dba.TrainerDbDao;
import com.epam.dao.impl.dba.TrainingDbDao;
import com.epam.dao.impl.dba.TrainingTypeDbDao;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;



/**
 * DbaConfig
 */

@Profile("dba")
@Configuration
@EnableTransactionManagement
public class DbaConfig {

    @Bean
    public RevokedTokenDao revokedTokenDao() {
        return new RevokedTokenDbDao();
    }

    @Bean
    public LoginAttemptDao loginAttemptDao() {
        return new LoginAttemptDbDao();
    }

    @Bean
    @Profile("dev | prod")
    public ApplicationRunner loadTrainingTypes(DataSource dataSource) {
        return args -> new ResourceDatabasePopulator(new ClassPathResource("db/training-type-data.sql"))
            .execute(dataSource);
    }

    @Bean(destroyMethod = "close") // Indica el metodo a llamar cuando al app context elimine el bean
    public DataSource dataSource(
        @Value("${hikari.pool.max-pool-size}") Integer maxPoolSize,
        @Value("${db.url}") String jdbcUrl,
        @Value("${db.username}") String user,
        @Value("${db.password}") String password,
        Environment environment

    ) {
        if (environment.acceptsProfiles(Profiles.of("dev & !prod")) && !jdbcUrl.startsWith("jdbc:h2:mem:")) {
            throw new IllegalStateException("The dev profile requires an in-memory H2 database");
        }
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(jdbcUrl);
        config.setUsername(user);
        config.setPassword(password);
        config.setMaximumPoolSize(maxPoolSize);
        return new HikariDataSource(config);
    }

    @Bean(destroyMethod = "close")
    public EntityManagerFactory entityManagerFactory(
        DataSource dataSource
    ) {
        return Persistence.createEntityManagerFactory(
            "motionblackgym",
            Map.of(
                JdbcSettings.JAKARTA_NON_JTA_DATASOURCE, dataSource
            )
        );
    }

    @Bean
    public PlatformTransactionManager transactionManager(
        EntityManagerFactory entityManagerFactory
    ) {
        return new JpaTransactionManager(entityManagerFactory);
    }

    @Bean
    public TrainingDao trainingDao() {
        return new TrainingDbDao();
    }

    @Bean
    public TrainingTypeDao trainingTypeDao() {
        return new TrainingTypeDbDao();
    }

    @Bean
    public TrainerDao trainerDao() {
        return new TrainerDbDao();
    }

    @Bean
    public TraineeDao traineeDao() {
        return new TraineeDbDao();
    }

}
