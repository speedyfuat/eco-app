package com.ecochain.auth.service;

import com.ecochain.auth.dto.LoginRequest;
import com.ecochain.auth.dto.LoginResponse;
import com.ecochain.auth.dto.RegisterRequest;
import com.ecochain.auth.dto.RegisterResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KeycloakServiceTest {

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private KeycloakService keycloakService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(keycloakService, "restTemplate", restTemplate);
        ReflectionTestUtils.setField(keycloakService, "serverUrl", "http://localhost:8080");
        ReflectionTestUtils.setField(keycloakService, "realm", "test-realm");
        ReflectionTestUtils.setField(keycloakService, "clientId", "test-client");
        ReflectionTestUtils.setField(keycloakService, "clientSecret", "test-secret");
        ReflectionTestUtils.setField(keycloakService, "adminUsername", "admin");
        ReflectionTestUtils.setField(keycloakService, "adminPassword", "admin-pass");
    }

    @Test
    void login_Success() {
        // Arrange
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("testuser");
        loginRequest.setPassword("password");

        Map<String, Object> responseBody = new HashMap<>();
        responseBody.put("access_token", "access-token-123");
        responseBody.put("refresh_token", "refresh-token-123");
        responseBody.put("expires_in", 300);

        ResponseEntity<Map> responseEntity = new ResponseEntity<>(responseBody, HttpStatus.OK);

        when(restTemplate.postForEntity(
            eq("http://localhost:8080/realms/test-realm/protocol/openid-connect/token"),
            any(HttpEntity.class),
            eq(Map.class)
        )).thenReturn(responseEntity);

        // Act
        LoginResponse response = keycloakService.login(loginRequest);

        // Assert
        assertNotNull(response);
        assertEquals("access-token-123", response.getAccessToken());
        assertEquals("refresh-token-123", response.getRefreshToken());
        assertEquals(300, response.getExpiresIn());
    }

    @Test
    void login_Failure() {
        // Arrange
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("testuser");
        loginRequest.setPassword("wrong-password");

        when(restTemplate.postForEntity(
            any(String.class),
            any(HttpEntity.class),
            eq(Map.class)
        )).thenReturn(new ResponseEntity<>(HttpStatus.UNAUTHORIZED));

        // Act & Assert
        assertThrows(RuntimeException.class, () -> keycloakService.login(loginRequest));
    }

    @Test
    void register_Success() {
        // Arrange - Mock Admin Token
        Map<String, Object> tokenBody = new HashMap<>();
        tokenBody.put("access_token", "admin-token");
        when(restTemplate.postForEntity(
            eq("http://localhost:8080/realms/master/protocol/openid-connect/token"),
            any(HttpEntity.class),
            eq(Map.class)
        )).thenReturn(new ResponseEntity<>(tokenBody, HttpStatus.OK));

        // Arrange - Mock User Creation
        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setUsername("newuser");
        registerRequest.setEmail("new@example.com");
        registerRequest.setPassword("password");
        registerRequest.setFirstName("New");
        registerRequest.setLastName("User");

        // Use HttpHeaders to mock location
        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.setLocation(URI.create("http://localhost:8080/admin/realms/test-realm/users/user-id-123"));

        when(restTemplate.postForEntity(
            eq("http://localhost:8080/admin/realms/test-realm/users"),
            any(HttpEntity.class),
            eq(String.class)
        )).thenReturn(new ResponseEntity<>(null, headers, HttpStatus.CREATED));

        // Act
        RegisterResponse response = keycloakService.register(registerRequest);

        // Assert
        assertNotNull(response);
        assertEquals("newuser", response.getUsername());
        assertTrue(response.getUserId().contains("user-id-123"));
    }
}
