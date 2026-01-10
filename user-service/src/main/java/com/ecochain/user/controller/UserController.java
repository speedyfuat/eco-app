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
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        if (userId == null) {
            // Fallback or demo mode if no header (e.g. keycloak token parsing not
            // implemented yet in gateway)
            // But checking proposal, it says "RETRIEVE authenticated user".
            // I'll throw 401 or similar if missing, but for now lets error.
            throw new RuntimeException("User not authenticated");
        }
        return ResponseEntity.ok(userService.getUserProfile(userId));
    }

    @PutMapping
    public ResponseEntity<UserProfileResponse> updateProfile(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestBody UpdateProfileRequest request) {
        if (userId == null) {
            throw new RuntimeException("User not authenticated");
        }
        return ResponseEntity.ok(userService.updateUserProfile(userId, request));
    }

    @PostMapping
    public ResponseEntity<UserProfileResponse> createUser(
            @RequestBody com.ecochain.user.dto.CreateUserRequest request) {
        return ResponseEntity.status(201).body(userService.createUser(request));
    }
}
