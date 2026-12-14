package com.epam.security;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

public final class ActuatorUserDetailsService implements UserDetailsService {
    private final String username;
    private final String passwordHash;

    public ActuatorUserDetailsService(String username, String password, PasswordEncoder encoder) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Actuator username and password must not be blank");
        }
        this.username = username;
        this.passwordHash = encoder.encode(password);
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        if (!this.username.equals(username)) {
            throw new UsernameNotFoundException("User not found");
        }
        return User.withUsername(this.username)
            .password(passwordHash)
            .authorities("ACTUATOR")
            .build();
    }
}
