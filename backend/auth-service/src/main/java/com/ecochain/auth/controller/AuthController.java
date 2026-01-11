package com.ecochain.auth.controller;

import com.ecochain.auth.dto.LoginRequest;
import com.ecochain.auth.dto.LoginResponse;
import com.ecochain.auth.dto.RegisterRequest;
import com.ecochain.auth.dto.RegisterResponse;
import com.ecochain.auth.service.KeycloakService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final KeycloakService keycloakService;

    public AuthController(KeycloakService keycloakService) {
        this.keycloakService = keycloakService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
        LoginResponse response = keycloakService.login(loginRequest);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            @Valid @RequestBody com.ecochain.auth.dto.RefreshTokenRequest request) {
        LoginResponse response = keycloakService.refreshToken(request.getRefreshToken());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest registerRequest) {
        RegisterResponse response = keycloakService.register(registerRequest);
        return ResponseEntity.status(201).body(response);
    }
}
