package com.epam.security;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;

import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.Test;

import com.epam.domain.exeception.InvalidCredentialsExcepcion;
import com.epam.dto.request.Credentials;
import com.epam.service.AuthenticationService;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

class AuthenticationAspectTest {
    private final AuthenticationService authentication = mock(AuthenticationService.class);
    private final ProceedingJoinPoint invocation = mock(ProceedingJoinPoint.class);
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final AuthenticationAspect aspect = new AuthenticationAspect(authentication, registry);

    @Test
    void authenticatesBeforeContinuing() throws Throwable {
        var result = new Object();
        when(invocation.getArgs()).thenReturn(new Object[] {new Credentials("user", "password")});
        when(invocation.proceed()).thenReturn(result);

        assertSame(result, aspect.checkAuthentication(invocation));

        var order = inOrder(authentication, invocation);
        order.verify(authentication).validateCredentials("user", "password");
        order.verify(invocation).proceed();
        assertEquals(1, registry.get("gym.facade.authentication.attempts").counter().count());
        assertEquals(0, registry.get("gym.facade.authentication.rejections").counter().count());
    }

    @Test
    void rejectsMissingCredentialsWithoutContinuing() throws Throwable {
        when(invocation.getArgs()).thenReturn(new Object[0]);

        assertThrows(IllegalArgumentException.class, () -> aspect.checkAuthentication(invocation));

        verify(invocation, never()).proceed();
        assertEquals(1, registry.get("gym.facade.authentication.attempts").counter().count());
        assertEquals(1, registry.get("gym.facade.authentication.rejections").counter().count());
    }

    @Test
    void rejectsInvalidCredentialsWithoutContinuing() throws Throwable {
        when(invocation.getArgs()).thenReturn(new Object[] {new Credentials("user", "wrong")});
        doThrow(new InvalidCredentialsExcepcion("user"))
            .when(authentication).validateCredentials("user", "wrong");

        assertThrows(InvalidCredentialsExcepcion.class, () -> aspect.checkAuthentication(invocation));

        verify(invocation, never()).proceed();
        assertEquals(1, registry.get("gym.facade.authentication.rejections").counter().count());
    }

    @Test
    void doesNotCountBusinessErrorsAsAuthenticationRejections() throws Throwable {
        when(invocation.getArgs()).thenReturn(new Object[] {new Credentials("user", "password")});
        when(invocation.proceed()).thenThrow(new IllegalArgumentException("Business error"));

        assertThrows(IllegalArgumentException.class, () -> aspect.checkAuthentication(invocation));

        assertEquals(1, registry.get("gym.facade.authentication.attempts").counter().count());
        assertEquals(0, registry.get("gym.facade.authentication.rejections").counter().count());
    }
}
