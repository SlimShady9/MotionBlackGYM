package com.epam.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.epam.service.AuthenticationService;
import com.epam.web.RequestFilter;

/**
 * SecurityConfig
 */
@Configuration
public class SecurityConfig {

    @Bean
    public FilterRegistrationBean<RequestFilter> securityFilter(
        AuthenticationService authenticationService
    ) {
        var registrationBean = new FilterRegistrationBean<RequestFilter>();

        registrationBean.setFilter(new RequestFilter(authenticationService));
        registrationBean.addUrlPatterns("/api/*");

        registrationBean.setOrder(1);
        return registrationBean;
    }

}
