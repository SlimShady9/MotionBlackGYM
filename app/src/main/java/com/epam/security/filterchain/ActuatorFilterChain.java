package com.epam.security.filterchain;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import com.epam.security.ActuatorUserDetailsService;

@Configuration
public class ActuatorFilterChain {

    @Bean
    @Order(1)
    public SecurityFilterChain actuatorSecurityChain(
        HttpSecurity http,
        ActuatorUserDetailsService userDetailsService
    ) throws Exception {
        var provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(new BCryptPasswordEncoder());
        http
            .securityMatcher("/actuator/**")
            .authenticationManager(new ProviderManager(provider))
            .authorizeHttpRequests(auth -> auth
                .anyRequest().authenticated()
            )
            .httpBasic(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    public ActuatorUserDetailsService actuatorUserDetailsService(
        @Value("${security.actuator.username}") String username,
        @Value("${security.actuator.password}") String password
    ) {
        return new ActuatorUserDetailsService(username, password, new BCryptPasswordEncoder());
    }
}
