package com.epam.security.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.ProviderManager;

import com.epam.security.JwtAuthenticationProvider;
import com.epam.service.AuthenticationService;
import com.epam.service.LoginAttemptService;


@Configuration
public class AuthenticationConfig {

    @Bean
    public JwtAuthenticationProvider jwtAuthenticationProvider(
        AuthenticationService authenticationService,
        LoginAttemptService loginAttemptService
    ) {
        return new JwtAuthenticationProvider(authenticationService, loginAttemptService);
    }

    @Bean
    public ProviderManager apiAuthenticationManager(
        JwtAuthenticationProvider jwtAuthenticationProvider
    ) {
        return new ProviderManager(jwtAuthenticationProvider);
    }

}
