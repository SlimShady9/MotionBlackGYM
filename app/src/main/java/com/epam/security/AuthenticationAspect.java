package com.epam.security;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;


import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Aspect
public class AuthenticationAspect {

    private final Counter attempts;
    private final Counter rejections;

    public AuthenticationAspect(MeterRegistry meterRegistry) {
        this.attempts = meterRegistry.counter("gym.facade.authentication.attempts");
        this.rejections = meterRegistry.counter("gym.facade.authentication.rejections");
    }

    @Around("execution(public * com.epam.facade.GymFacade.*(..))"
        + " && !execution(* com.epam.facade.GymFacade.createTrainee(com.epam.dto.request.CreateTraineeRequest))"
        + " && !execution(* com.epam.facade.GymFacade.createTrainer(com.epam.dto.request.CreateTrainerRequest))"
        + " && !execution(* com.epam.facade.GymFacade.validateCredentials(com.epam.dto.request.Credentials))"
        + " && !execution(* com.epam.facade.GymFacade.changePassword(com.epam.dto.request.ChangePasswordRequest))")
    public Object checkAuthentication(ProceedingJoinPoint jointPoint) throws Throwable {
        attempts.increment();
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
            || authentication instanceof AnonymousAuthenticationToken) {
            rejections.increment();
            log.warn("Facade authentication rejected");
            throw new AuthenticationCredentialsNotFoundException("Authentication is required");
        }
        log.debug("Facade authentication succeeded");
        return jointPoint.proceed();
    }
}
