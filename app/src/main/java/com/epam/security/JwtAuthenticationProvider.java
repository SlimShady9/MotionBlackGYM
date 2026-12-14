package com.epam.security;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;

import com.epam.domain.exeception.InactiveUserException;
import com.epam.domain.exeception.InvalidCredentialsExcepcion;
import com.epam.service.AuthenticationService;
import com.epam.service.LoginAttemptService;

import lombok.AllArgsConstructor;

/**
 * JwtAuthenticationProvider
 */
@AllArgsConstructor
public class JwtAuthenticationProvider implements AuthenticationProvider{

    private final AuthenticationService authenticationService;
    private final LoginAttemptService loginAttemptService;

	@Override
	public @Nullable Authentication authenticate(Authentication authentication) throws AuthenticationException {
        if (!supports(authentication.getClass())) {
            return null;
        }
        String username = authentication.getName();
        if (username == null || username.isBlank()
            || !(authentication.getCredentials() instanceof String password) || password.isBlank()) {
            throw new BadCredentialsException("Invalid credentials");
        }
        var userId = authenticationService.findUserIdByUsername(username)
            .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        if (loginAttemptService.hasReachedMaxAttempts(userId)) {
            throw new BadCredentialsException("Invalid credentials");
        }
        try {
            var user = authenticationService.validateCredentials(username, password);
            if (!Objects.equals(userId, user.getUserId())) {
                throw new BadCredentialsException("Invalid credentials");
            }
        } catch (InvalidCredentialsExcepcion | InactiveUserException exception) {
            loginAttemptService.recordFailedAttempt(userId);
            throw new BadCredentialsException("Invalid credentials", exception);
        }
        if (!loginAttemptService.recordSuccessfulAttempt(userId)) {
            throw new BadCredentialsException("Invalid credentials");
        }
        return UsernamePasswordAuthenticationToken.authenticated(userId.toString(), null, List.of());
	}

	@Override
	public boolean supports(Class<?> authentication) {
		return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
	}

}
