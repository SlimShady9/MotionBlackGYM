package com.epam;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Stream;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;

public final class TestApplicationContext {

    @Configuration
    @EnableAutoConfiguration(exclude = {
        DataSourceAutoConfiguration.class,
        HibernateJpaAutoConfiguration.class
    })
    static class BootConfiguration {
    }

    private TestApplicationContext() {
    }

    public static ConfigurableApplicationContext start(String profile, Class<?>... sources) {
        return start(profile, Map.of(), sources);
    }

    public static ConfigurableApplicationContext start(
        String profile,
        Map<String, ?> properties,
        Class<?>... sources
    ) {
        var bootSources = Stream.concat(Stream.of(BootConfiguration.class), Arrays.stream(sources))
            .toArray(Class<?>[]::new);
        var args = Stream.concat(
            Stream.of("--spring.profiles.active=" + profile),
            properties.entrySet().stream()
                .map(entry -> "--" + entry.getKey() + "=" + entry.getValue())
        ).toArray(String[]::new);
        return new SpringApplicationBuilder(bootSources)
            .web(WebApplicationType.NONE)
            .run(args);
    }
}
