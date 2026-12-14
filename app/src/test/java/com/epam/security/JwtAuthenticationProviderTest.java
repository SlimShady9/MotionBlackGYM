package com.epam.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import com.epam.domain.Trainee;
import com.epam.domain.exeception.InactiveUserException;
import com.epam.domain.exeception.InvalidCredentialsExcepcion;
import com.epam.facade.GymFacade;
import com.epam.security.jwt.JwtService;
import com.epam.service.AuthenticationService;
import com.epam.service.LoginAttemptService;
import com.epam.web.ApiModels.Login;
import com.epam.web.AuthenticationController;

class JwtAuthenticationProviderTest {
    private final AuthenticationService authenticationService = mock(AuthenticationService.class);
    private final LoginAttemptService loginAttemptService = mock(LoginAttemptService.class);
    private final JwtAuthenticationProvider provider = new JwtAuthenticationProvider(
        authenticationService, loginAttemptService);

    @Test
    void authenticatesWithUserIdAndWithoutPassword() {
        var user = new Trainee();
        user.setUserId(42);
        when(authenticationService.findUserIdByUsername("user")).thenReturn(Optional.of(42));
        when(loginAttemptService.recordSuccessfulAttempt(42)).thenReturn(true);
        when(authenticationService.validateCredentials("user", "password")).thenReturn(user);

        var result = provider.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated("user", "password"));

        assertTrue(result.isAuthenticated());
        assertEquals("42", result.getPrincipal());
        assertNull(result.getCredentials());
        assertTrue(result.getAuthorities().isEmpty());
    }

    @Test
    void rejectsIncorrectCredentialsAndInactiveUsers() {
        when(authenticationService.findUserIdByUsername("user")).thenReturn(Optional.of(42));
        when(authenticationService.validateCredentials("user", "password"))
            .thenThrow(new InvalidCredentialsExcepcion("user"))
            .thenThrow(new InactiveUserException());

        for (int attempt = 0; attempt < 2; attempt++) {
            var failure = assertThrows(BadCredentialsException.class, () -> provider.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("user", "password")));
            assertEquals("Invalid credentials", failure.getMessage());
        }
        verify(loginAttemptService, org.mockito.Mockito.times(2)).recordFailedAttempt(42);
    }

    @Test
    void rejectsMissingOrNonStringPasswords() {
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated("user", null)));
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated("user", 123)));
    }

    @Test
    void loginUsesManagerToIssueTokenForAuthenticatedUser() {
        var user = new Trainee();
        user.setUserId(42);
        when(authenticationService.findUserIdByUsername("user")).thenReturn(Optional.of(42));
        when(loginAttemptService.recordSuccessfulAttempt(42)).thenReturn(true);
        when(authenticationService.validateCredentials("user", "password")).thenReturn(user);
        var jwtService = jwtService();
        var controller = new AuthenticationController(
            mock(GymFacade.class), jwtService, Duration.ofMinutes(15), new ProviderManager(provider));

        var token = controller.login(new Login("user", "password"));

        assertEquals("42", jwtService.verify(token).orElseThrow().subject());
        verify(authenticationService).validateCredentials("user", "password");
    }

    @Test
    void loginDoesNotIssueTokenForInvalidCredentials() {
        when(authenticationService.findUserIdByUsername("user")).thenReturn(Optional.of(42));
        when(authenticationService.validateCredentials("user", "wrong"))
            .thenThrow(new InvalidCredentialsExcepcion("user"));
        var jwtService = mock(JwtService.class);
        var controller = new AuthenticationController(
            mock(GymFacade.class), jwtService, Duration.ofMinutes(15), new ProviderManager(provider));

        assertThrows(BadCredentialsException.class, () -> controller.login(new Login("user", "wrong")));
        verify(jwtService, never()).createToken(
            org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsSuccessfulPasswordIfAnotherAttemptLockedTheAccount() {
        var user = new Trainee();
        user.setUserId(42);
        when(authenticationService.findUserIdByUsername("user")).thenReturn(Optional.of(42));
        when(authenticationService.validateCredentials("user", "password")).thenReturn(user);
        when(loginAttemptService.recordSuccessfulAttempt(42)).thenReturn(false);

        assertThrows(BadCredentialsException.class, () -> provider.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated("user", "password")));
    }

    @Test
    void rejectsLockedUserWithoutCheckingPassword() {
        when(authenticationService.findUserIdByUsername("user")).thenReturn(Optional.of(42));
        when(loginAttemptService.hasReachedMaxAttempts(42)).thenReturn(true);

        assertThrows(BadCredentialsException.class, () -> provider.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated("user", "password")));
        verify(authenticationService, never()).validateCredentials("user", "password");
    }

    private static JwtService jwtService() {
        var secret = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        return new JwtService(Base64.getEncoder().encodeToString(secret));
    }
}
