package com.epam.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

class AuthenticationAspectTest {
    private final ProceedingJoinPoint invocation = mock(ProceedingJoinPoint.class);
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final AuthenticationAspect aspect = new AuthenticationAspect(registry);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void proceedsWithAuthenticatedPrincipal() throws Throwable {
        var result = new Object();
        SecurityContextHolder.getContext().setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated("1", null, List.of()));
        when(invocation.proceed()).thenReturn(result);

        assertSame(result, aspect.checkAuthentication(invocation));
        assertEquals(1, registry.get("gym.facade.authentication.attempts").counter().count());
        assertEquals(0, registry.get("gym.facade.authentication.rejections").counter().count());
    }

    @Test
    void rejectsMissingAuthentication() throws Throwable {
        assertThrows(AuthenticationCredentialsNotFoundException.class, () -> aspect.checkAuthentication(invocation));
        verify(invocation, never()).proceed();
        assertEquals(1, registry.get("gym.facade.authentication.rejections").counter().count());
    }

    @Test
    void doesNotCountBusinessErrorsAsAuthenticationRejections() throws Throwable {
        SecurityContextHolder.getContext().setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated("1", null, List.of()));
        when(invocation.proceed()).thenThrow(new IllegalArgumentException("Business error"));

        assertThrows(IllegalArgumentException.class, () -> aspect.checkAuthentication(invocation));
        assertEquals(0, registry.get("gym.facade.authentication.rejections").counter().count());
    }
}
