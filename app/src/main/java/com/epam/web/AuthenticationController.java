package com.epam.web;

import java.util.Objects;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.epam.dto.request.ChangePasswordRequest;
import com.epam.dto.request.Credentials;
import com.epam.facade.GymFacade;
import com.epam.web.ApiModels.PasswordChange;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class AuthenticationController {
    private final GymFacade facade;

    public AuthenticationController(GymFacade facade) { this.facade = facade; }

    @Operation(summary = "Verify credentials")
    @GetMapping("/authentication")
    public ResponseEntity<Void> login(@RequestAttribute(RequestFilter.CREDENTIALS) Credentials credentials) {
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Change a password")
    @PutMapping("/users/{username}/password")
    public ResponseEntity<Void> changePassword(@RequestAttribute(RequestFilter.CREDENTIALS) Credentials credentials,
        @PathVariable String username, @Valid @RequestBody PasswordChange request) {
        if (!Objects.equals(username, credentials.username())) {
            throw new IllegalArgumentException("The authenticated username must match the requested user");
        }
        facade.changePassword(new ChangePasswordRequest(username, request.oldPassword(), request.newPassword()));
        return ResponseEntity.ok().build();
    }
}
