package com.epam.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * AppConfig
 */
@Configuration
@Import({
    InMemConfig.class,
    DbaConfig.class,
    ServiceConfig.class
})
public class AppConfig {
}
