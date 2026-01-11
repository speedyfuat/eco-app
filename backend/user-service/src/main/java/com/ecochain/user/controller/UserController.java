package com.ecochain.user.controller;

import com.ecochain.user.dto.UpdateProfileRequest;
import com.ecochain.user.dto.UserProfileResponse;
import com.ecochain.user.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/profile")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ResponseEntity<UserProfileResponse> getProfile(
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.jwt.Jwt principal) {
        String userId = principal.getSubject();
        return ResponseEntity.ok(userService.getUserProfile(userId));
    }

    @PutMapping
    public ResponseEntity<UserProfileResponse> updateProfile(
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.jwt.Jwt principal,
            @RequestBody UpdateProfileRequest request) {
        String userId = principal.getSubject();
        return ResponseEntity.ok(userService.updateUserProfile(userId, request));
    }

    @PostMapping
    public ResponseEntity<UserProfileResponse> createUser(
            @RequestBody com.ecochain.user.dto.CreateUserRequest request) {
        // This endpoint should only be called by Auth Service with a valid token
        return ResponseEntity.status(201).body(userService.createUser(request));
    }
}
