package com.epam.security;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

import com.epam.dto.request.Credentials;
import com.epam.service.AuthenticationService;
import com.epam.service.util.validator.AuthenticationValidator;

@Aspect
public class AuthenticationAspect {

    private final AuthenticationService authenticationService;

    public AuthenticationAspect(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @Around("execution(public * com.epam.facade.GymFacade.*(..))"
        + " && !execution(* com.epam.facade.GymFacade.createTrainee(com.epam.dto.request.CreateTraineeRequest))"
        + " && !execution(* com.epam.facade.GymFacade.createTrainer(com.epam.dto.request.CreateTrainerRequest))"
        + " && !execution(* com.epam.facade.GymFacade.changePassword(com.epam.dto.request.ChangePasswordRequest))")
    public Object checkAuthentication(ProceedingJoinPoint jointPoint) throws Throwable {
        var arguments = jointPoint.getArgs();
        if (arguments.length == 0 || !(arguments[0] instanceof Credentials credentials)) {
            throw new IllegalArgumentException("Credentials are required");
        }
        AuthenticationValidator.validateUsername(credentials.username());
        AuthenticationValidator.validatePassword(credentials.password());
        authenticationService.validateCredentials(credentials.username(), credentials.password());
        return jointPoint.proceed();
    }
}
