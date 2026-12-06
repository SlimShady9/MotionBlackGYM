package com.epam.service.util;

import java.util.Objects;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

public class PasswordHasher {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public String hashPassword(String rawPassword) {
        Objects.requireNonNull(rawPassword, "Password must not be null");
        return passwordEncoder.encode(rawPassword);
    }

    public boolean matches(String rawPassword, String encodedPassword) {
        Objects.requireNonNull(rawPassword, "Password must not be null");
        Objects.requireNonNull(encodedPassword, "Encoded password must not be null");
        return passwordEncoder.matches(rawPassword, encodedPassword);
    }
}
