package com.ecochain.auth.service;

import com.ecochain.auth.dto.LoginRequest;
import com.ecochain.auth.dto.LoginResponse;
import com.ecochain.auth.dto.RegisterRequest;
import com.ecochain.auth.dto.RegisterResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Service
public class KeycloakService {

    @Value("${keycloak.server-url}")
    private String serverUrl;

    @Value("${keycloak.realm}")
    private String realm;

    @Value("${keycloak.client-id}")
    private String clientId;

    @Value("${keycloak.client-secret}")
    private String clientSecret;

    @Value("${keycloak.admin-username}")
    private String adminUsername;

    @Value("${keycloak.admin-password}")
    private String adminPassword;

    private RestTemplate restTemplate = new RestTemplate();

    public KeycloakService() {
    }

    private String getAdminToken() {
        String tokenEndpoint = serverUrl + "/realms/master/protocol/openid-connect/token";

        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        formData.add("grant_type", "password");
        formData.add("client_id", "admin-cli");
        formData.add("username", adminUsername);
        formData.add("password", adminPassword);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(formData, headers);
        ResponseEntity<Map> response = restTemplate.postForEntity(tokenEndpoint, request, Map.class);

        if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
            return (String) response.getBody().get("access_token");
        }
        throw new RuntimeException("Failed to obtain admin token from Keycloak");
    }

    public LoginResponse login(LoginRequest loginRequest) {
        String tokenEndpoint = serverUrl + "/realms/" + realm + "/protocol/openid-connect/token";

        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        formData.add("grant_type", "password");
        formData.add("client_id", clientId);
        formData.add("client_secret", clientSecret);
        formData.add("username", loginRequest.getUsername());
        formData.add("password", loginRequest.getPassword());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(formData, headers);
        ResponseEntity<Map> response = restTemplate.postForEntity(tokenEndpoint, request, Map.class);

        if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
            Map<String, Object> body = response.getBody();
            return new LoginResponse(
                    (String) body.get("access_token"),
                    (String) body.get("refresh_token"),
                    "Bearer",
                    ((Number) body.getOrDefault("expires_in", 300)).intValue());
        }
        throw new RuntimeException("Login failed: Invalid credentials");
    }

    public LoginResponse refreshToken(String refreshToken) {
        String tokenEndpoint = serverUrl + "/realms/" + realm + "/protocol/openid-connect/token";

        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        formData.add("grant_type", "refresh_token");
        formData.add("client_id", clientId);
        formData.add("client_secret", clientSecret);
        formData.add("refresh_token", refreshToken);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(formData, headers);
        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(tokenEndpoint, request, Map.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                Map<String, Object> body = response.getBody();
                return new LoginResponse(
                        (String) body.get("access_token"),
                        (String) body.get("refresh_token"),
                        "Bearer",
                        ((Number) body.getOrDefault("expires_in", 300)).intValue());
            }
        } catch (Exception e) {
            throw new RuntimeException("Refresh token failed: " + e.getMessage());
        }
        throw new RuntimeException("Refresh token failed");
    }

    public RegisterResponse register(RegisterRequest registerRequest) {
        String adminToken = getAdminToken();
        String usersEndpoint = serverUrl + "/admin/realms/" + realm + "/users";

        Map<String, Object> userBody = new HashMap<>();
        userBody.put("username", registerRequest.getUsername());
        userBody.put("email", registerRequest.getEmail());
        userBody.put("firstName", registerRequest.getFirstName());
        userBody.put("lastName", registerRequest.getLastName());
        userBody.put("enabled", true);
        userBody.put("emailVerified", false);
        userBody.put("credentials", Collections.singletonList(
                Map.of(
                        "type", "password",
                        "value", registerRequest.getPassword(),
                        "temporary", false)));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(adminToken);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(userBody, headers);
        ResponseEntity<String> response = restTemplate.postForEntity(usersEndpoint, request, String.class);

        if (response.getStatusCode() == HttpStatus.CREATED) {
            String location = response.getHeaders().getLocation().toString();
            String userId = location.substring(location.lastIndexOf("/") + 1);

            try {
                createUserInUserService(registerRequest, userId);
            } catch (Exception e) {
                // Log but don't fail the registration response for now, or maybe we should?
                // For now, let's print stack trace
                e.printStackTrace();
            }

            return new RegisterResponse(
                    location,
                    registerRequest.getUsername(),
                    "User created successfully");
        }
        throw new RuntimeException("User registration failed");
    }

    private void createUserInUserService(RegisterRequest registerRequest, String keycloakId) {
        String userServiceUrl = "http://user-service:8082/api/users/profile";

        Map<String, String> request = new HashMap<>();
        request.put("username", registerRequest.getUsername());
        request.put("email", registerRequest.getEmail());
        request.put("firstName", registerRequest.getFirstName());
        request.put("lastName", registerRequest.getLastName());
        request.put("keycloakId", keycloakId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, String>> entity = new HttpEntity<>(request, headers);
        restTemplate.postForEntity(userServiceUrl, entity, Void.class);
    }
}
