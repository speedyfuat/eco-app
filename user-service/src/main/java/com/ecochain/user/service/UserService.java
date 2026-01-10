package com.ecochain.user.service;

import com.ecochain.user.dto.UpdateProfileRequest;
import com.ecochain.user.dto.UserProfileResponse;
import com.ecochain.user.entity.User;
import com.ecochain.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserProfileResponse getUserProfile(String userId) {
        // Assuming userId passed is the username or keycloakId or internal ID.
        // For strict alignment, let's assume it attempts to find by ID or Username
        User user = null;
        try {
            Long id = Long.parseLong(userId);
            user = userRepository.findById(id).orElse(null);
        } catch (NumberFormatException e) {
            // Not a long id
        }

        if (user == null) {
            user = userRepository.findByUsername(userId).orElseThrow(() -> new RuntimeException("User not found"));
        }

        return mapToProfileResponse(user);
    }

    @Transactional
    public UserProfileResponse updateUserProfile(String userId, UpdateProfileRequest request) {
        User user = null;
        try {
            Long id = Long.parseLong(userId);
            user = userRepository.findById(id).orElse(null);
        } catch (NumberFormatException e) {
        }

        if (user == null) {
            user = userRepository.findByUsername(userId).orElseThrow(() -> new RuntimeException("User not found"));
        }

        if (request.getFirstName() != null)
            user.setFirstName(request.getFirstName());
        if (request.getLastName() != null)
            user.setLastName(request.getLastName());
        if (request.getPhoneNumber() != null)
            user.setPhoneNumber(request.getPhoneNumber());
        if (request.getAvatarUrl() != null)
            user.setAvatarUrl(request.getAvatarUrl());
        if (request.getPreferredUnit() != null)
            user.setPreferredUnit(request.getPreferredUnit());

        // Update full name
        if (request.getFirstName() != null || request.getLastName() != null) {
            user.setFullName((user.getFirstName() != null ? user.getFirstName() : "") + " "
                    + (user.getLastName() != null ? user.getLastName() : ""));
            user.setFullName(user.getFullName().trim());
        }

        user = userRepository.save(user);
        return mapToProfileResponse(user);
    }

    private UserProfileResponse mapToProfileResponse(User user) {
        return UserProfileResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .fullName(user.getFullName())
                .avatarUrl(user.getAvatarUrl())
                .phoneNumber(user.getPhoneNumber())
                .role(user.getRole() != null ? user.getRole().name() : null)
                .status(user.getStatus() != null ? user.getStatus().name() : null)
                .preferredUnit(user.getPreferredUnit())
                .organizationId(user.getOrganization() != null ? user.getOrganization().getId() : null)
                .organizationName(user.getOrganization() != null ? user.getOrganization().getName() : null)
                .build();
    }
}
