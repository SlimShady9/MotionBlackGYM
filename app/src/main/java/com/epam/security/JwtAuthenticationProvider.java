package com.epam.security;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;

import com.epam.facade.GymFacade;
import com.epam.domain.exeception.InactiveUserException;
import com.epam.domain.exeception.InvalidCredentialsExcepcion;
import com.epam.dto.request.Credentials;

import lombok.AllArgsConstructor;

/**
 * JwtAuthenticationProvider
 */
@AllArgsConstructor
public class JwtAuthenticationProvider implements AuthenticationProvider{

    private final GymFacade gymFacade;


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
        try {
            var user = gymFacade.validateCredentials(new Credentials(username, password));
            var userId = Objects.requireNonNull(user.getUserId(), "Authenticated user must have an ID");
            return UsernamePasswordAuthenticationToken.authenticated(userId.toString(), null, List.of());
        } catch (InvalidCredentialsExcepcion | InactiveUserException exception) {
            throw new BadCredentialsException("Invalid credentials", exception);
        }
	}

	@Override
	public boolean supports(Class<?> authentication) {
		return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
	}



}
