package com.epam.web;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.epam.security.jwt.JwtService;
import com.epam.dto.request.ChangePasswordRequest;
import com.epam.dto.request.Credentials;
import com.epam.facade.GymFacade;
import com.epam.web.ApiModels.Login;
import com.epam.web.ApiModels.PasswordChange;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class AuthenticationController {
    private final GymFacade facade;
    private final JwtService jwtService;
    private final Duration tokenLifetime;

    public AuthenticationController(
        GymFacade facade,
        JwtService jwtService,
        Duration tokenLifetime
    ) {
         this.facade = facade;
         this.jwtService = jwtService;
         if (tokenLifetime == null || tokenLifetime.compareTo(Duration.ofSeconds(2)) < 0) {
             throw new IllegalArgumentException("JWT lifetime must be at least two seconds");
         }
         this.tokenLifetime = tokenLifetime;
    }

    @Operation(summary = "Login within a user credentials")
    @PostMapping("/login")
    public String login(@Valid @RequestBody Login login) {
        var user = facade.validateCredentials(new Credentials(login.username(), login.password()));
        var token = jwtService.createToken(Objects.requireNonNull(user.getUserId()).toString(),
            Instant.now().plus(tokenLifetime));
        return token;
    }

    @Operation(summary = "Change a password")
    @PutMapping("/users/{username}/password")
    public ResponseEntity<Void> changePassword(Authentication authentication,
        @PathVariable String username, @Valid @RequestBody PasswordChange request) {
        var user = facade.validateCredentials(new Credentials(username, request.oldPassword()));
        if (!Objects.equals(user.getUserId().toString(), authentication.getName())) {
            return ResponseEntity.status(403).build();
        }
        facade.changePassword(new ChangePasswordRequest(username, request.oldPassword(), request.newPassword()));
        return ResponseEntity.ok().build();
    }
}
