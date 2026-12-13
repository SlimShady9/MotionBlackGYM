package com.epam.security;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

import com.epam.domain.exeception.InactiveUserException;
import com.epam.domain.exeception.InvalidCredentialsExcepcion;
import com.epam.dto.request.Credentials;
import com.epam.service.AuthenticationService;
import com.epam.service.util.validator.AuthenticationValidator;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Aspect
public class AuthenticationAspect {

    private final AuthenticationService authenticationService;
    private final Counter attempts;
    private final Counter rejections;

    public AuthenticationAspect(AuthenticationService authenticationService, MeterRegistry meterRegistry) {
        this.authenticationService = authenticationService;
        this.attempts = meterRegistry.counter("gym.facade.authentication.attempts");
        this.rejections = meterRegistry.counter("gym.facade.authentication.rejections");
    }

    @Around("execution(public * com.epam.facade.GymFacade.*(..))"
        + " && !execution(* com.epam.facade.GymFacade.createTrainee(com.epam.dto.request.CreateTraineeRequest))"
        + " && !execution(* com.epam.facade.GymFacade.createTrainer(com.epam.dto.request.CreateTrainerRequest))"
        + " && !execution(* com.epam.facade.GymFacade.changePassword(com.epam.dto.request.ChangePasswordRequest))")
    public Object checkAuthentication(ProceedingJoinPoint jointPoint) throws Throwable {
        attempts.increment();
        try {
            var arguments = jointPoint.getArgs();
            if (arguments.length == 0 || !(arguments[0] instanceof Credentials credentials)) {
                throw new IllegalArgumentException("Credentials are required");
            }
            AuthenticationValidator.validateUsername(credentials.username());
            AuthenticationValidator.validatePassword(credentials.password());
            authenticationService.validateCredentials(credentials.username(), credentials.password());
        } catch (IllegalArgumentException | InvalidCredentialsExcepcion | InactiveUserException exception) {
            rejections.increment();
            log.warn("Facade authentication rejected");
            throw exception;
        }
        log.debug("Facade authentication succeeded");
        return jointPoint.proceed();
    }
}
