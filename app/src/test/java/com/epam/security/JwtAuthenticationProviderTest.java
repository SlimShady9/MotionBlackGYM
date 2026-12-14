package com.epam.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import com.epam.domain.Trainee;
import com.epam.domain.exeception.InactiveUserException;
import com.epam.domain.exeception.InvalidCredentialsExcepcion;
import com.epam.dto.request.Credentials;
import com.epam.facade.GymFacade;

class JwtAuthenticationProviderTest {
    private final GymFacade facade = mock(GymFacade.class);
    private final JwtAuthenticationProvider provider = new JwtAuthenticationProvider(facade);

    @Test
    void authenticatesWithUserIdAndWithoutPassword() {
        var user = new Trainee();
        user.setUserId(42);
        when(facade.validateCredentials(new Credentials("user", "password"))).thenReturn(user);

        var result = provider.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated("user", "password"));

        assertTrue(result.isAuthenticated());
        assertEquals("42", result.getPrincipal());
        assertNull(result.getCredentials());
        assertTrue(result.getAuthorities().isEmpty());
    }

    @Test
    void rejectsIncorrectCredentialsAndInactiveUsers() {
        var credentials = new Credentials("user", "password");
        when(facade.validateCredentials(credentials))
            .thenThrow(new InvalidCredentialsExcepcion("user"))
            .thenThrow(new InactiveUserException());

        for (int attempt = 0; attempt < 2; attempt++) {
            var failure = assertThrows(BadCredentialsException.class, () -> provider.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("user", "password")));
            assertEquals("Invalid credentials", failure.getMessage());
        }
    }

    @Test
    void rejectsMissingOrNonStringPasswords() {
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated("user", null)));
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated("user", 123)));
    }
}
