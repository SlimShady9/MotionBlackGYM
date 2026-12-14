package com.epam.web;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.epam.security.jwt.JwtService;
import com.epam.security.jwt.JwtService.VerifiedToken;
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
    private final AuthenticationManager authenticationManager;

    public AuthenticationController(
        GymFacade facade,
        JwtService jwtService,
        @Value("${security.jwt.lifetime}") Duration tokenLifetime,
        @Qualifier("apiAuthenticationManager") AuthenticationManager authenticationManager
    ) {
         this.facade = facade;
         this.jwtService = jwtService;
         if (tokenLifetime == null || tokenLifetime.compareTo(Duration.ofSeconds(2)) < 0) {
             throw new IllegalArgumentException("JWT lifetime must be at least two seconds");
         }
         this.tokenLifetime = tokenLifetime;
         this.authenticationManager = authenticationManager;
    }

    @Operation(summary = "Login within a user credentials")
    @PostMapping("/login")
    public String login(@Valid @RequestBody Login login) {
        var user = new UsernamePasswordAuthenticationToken(login.username(), login.password());
        var auth = authenticationManager.authenticate(user);
        var token = jwtService.createToken(Objects.requireNonNull(auth.getName()).toString(),
            Instant.now().plus(tokenLifetime));
        return token;
    }

    @Operation(summary = "Revoke the current JWT")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(Authentication authentication) {
        if (!(authentication.getDetails() instanceof VerifiedToken token)) {
            throw new IllegalStateException("Verified token details are required for logout");
        }
        facade.revokeToken(token.tokenId(), token.expiresAt());
        return ResponseEntity.noContent().build();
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
