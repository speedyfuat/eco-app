package com.ecochain.user.integration;

import com.ecochain.user.entity.Organization;
import com.ecochain.user.entity.User;
import com.ecochain.user.repository.OrganizationRepository;
import com.ecochain.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@ActiveProfiles("test")
@Transactional
class UserServiceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgresContainer = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("ecochain_test_users")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void setProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgresContainer::getJdbcUrl);
        registry.add("spring.datasource.username", postgresContainer::getUsername);
        registry.add("spring.datasource.password", postgresContainer::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.liquibase.enabled", () -> "false");
    }

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrganizationRepository organizationRepository;

    private Organization testOrganization;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        organizationRepository.deleteAll();

        testOrganization = Organization.builder()
                .name("Test Organization")
                .slug("test-org")
                .description("Test organization for integration tests")
                .status(Organization.OrganizationStatus.ACTIVE)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        testOrganization = organizationRepository.save(testOrganization);
    }

    @Test
    void testCreateAndRetrieveUser() {
        User user = User.builder()
                .email("test@example.com")
                .username("testuser")
                .password("hashedPassword123")
                .firstName("Test")
                .lastName("User")
                .fullName("Test User")
                .role(User.UserRole.ANALYST)
                .status(User.UserStatus.ACTIVE)
                .emailVerified(true)
                .emailVerifiedAt(LocalDateTime.now())
                .organization(testOrganization)
                .failedLoginAttempts(0)
                .build();

        User savedUser = userRepository.save(user);

        assertNotNull(savedUser.getId());
        assertNotNull(savedUser.getCreatedAt());
        assertEquals("test@example.com", savedUser.getEmail());
        assertEquals("testuser", savedUser.getUsername());
        assertEquals(User.UserRole.ANALYST, savedUser.getRole());
        assertEquals(User.UserStatus.ACTIVE, savedUser.getStatus());
        assertEquals(testOrganization.getId(), savedUser.getOrganizationId());
    }

    @Test
    void testFindByEmail() {
        User user = User.builder()
                .email("findme@example.com")
                .username("findme")
                .password("hashedPassword123")
                .firstName("Find")
                .lastName("Me")
                .fullName("Find Me")
                .role(User.UserRole.PROJECT_MANAGER)
                .status(User.UserStatus.ACTIVE)
                .emailVerified(true)
                .emailVerifiedAt(LocalDateTime.now())
                .organization(testOrganization)
                .failedLoginAttempts(0)
                .build();

        userRepository.save(user);

        Optional<User> foundUser = userRepository.findByEmail("findme@example.com");

        assertTrue(foundUser.isPresent());
        assertEquals("findme@example.com", foundUser.get().getEmail());
        assertEquals("Find Me", foundUser.get().getFullName());
    }

    @Test
    void testFindByUsername() {
        User user = User.builder()
                .email("username@test.com")
                .username("uniqueusername")
                .password("hashedPassword123")
                .firstName("Unique")
                .lastName("Username")
                .fullName("Unique Username")
                .role(User.UserRole.VIEWER)
                .status(User.UserStatus.ACTIVE)
                .emailVerified(true)
                .emailVerifiedAt(LocalDateTime.now())
                .organization(testOrganization)
                .failedLoginAttempts(0)
                .build();

        userRepository.save(user);

        Optional<User> foundUser = userRepository.findByUsername("uniqueusername");

        assertTrue(foundUser.isPresent());
        assertEquals("uniqueusername", foundUser.get().getUsername());
        assertEquals(User.UserRole.VIEWER, foundUser.get().getRole());
    }

    @Test
    void testUserOrganizationRelationship() {
        User user1 = User.builder()
                .email("user1@example.com")
                .username("user1")
                .password("hashedPassword123")
                .firstName("User")
                .lastName("One")
                .fullName("User One")
                .role(User.UserRole.ORG_ADMIN)
                .status(User.UserStatus.ACTIVE)
                .emailVerified(true)
                .emailVerifiedAt(LocalDateTime.now())
                .organization(testOrganization)
                .failedLoginAttempts(0)
                .build();

        User user2 = User.builder()
                .email("user2@example.com")
                .username("user2")
                .password("hashedPassword123")
                .firstName("User")
                .lastName("Two")
                .fullName("User Two")
                .role(User.UserRole.ANALYST)
                .status(User.UserStatus.ACTIVE)
                .emailVerified(true)
                .emailVerifiedAt(LocalDateTime.now())
                .organization(testOrganization)
                .failedLoginAttempts(0)
                .build();

        userRepository.save(user1);
        userRepository.save(user2);

        org.springframework.data.domain.Page<User> orgUsers = 
                userRepository.findByOrganizationId(testOrganization.getId(), 
                        org.springframework.data.domain.PageRequest.of(0, 10));

        assertEquals(2, orgUsers.getTotalElements());
        assertTrue(orgUsers.getContent().stream()
                .allMatch(u -> u.getOrganizationId().equals(testOrganization.getId())));
    }

    @Test
    void testUniqueEmailConstraint() {
        User user1 = User.builder()
                .email("duplicate@example.com")
                .username("user1")
                .password("hashedPassword123")
                .firstName("User")
                .lastName("One")
                .fullName("User One")
                .role(User.UserRole.ANALYST)
                .status(User.UserStatus.ACTIVE)
                .emailVerified(true)
                .emailVerifiedAt(LocalDateTime.now())
                .organization(testOrganization)
                .failedLoginAttempts(0)
                .build();

        userRepository.save(user1);

        User user2 = User.builder()
                .email("duplicate@example.com")
                .username("user2")
                .password("hashedPassword123")
                .firstName("User")
                .lastName("Two")
                .fullName("User Two")
                .role(User.UserRole.ANALYST)
                .status(User.UserStatus.ACTIVE)
                .emailVerified(true)
                .emailVerifiedAt(LocalDateTime.now())
                .organization(testOrganization)
                .failedLoginAttempts(0)
                .build();

        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () -> {
            userRepository.save(user2);
            userRepository.flush();
        });
    }

    @Test
    void testUserStatusTransitions() {
        User user = User.builder()
                .email("status@test.com")
                .username("statususer")
                .password("hashedPassword123")
                .firstName("Status")
                .lastName("User")
                .fullName("Status User")
                .role(User.UserRole.ANALYST)
                .status(User.UserStatus.PENDING_VERIFICATION)
                .emailVerified(false)
                .organization(testOrganization)
                .failedLoginAttempts(0)
                .build();

        User savedUser = userRepository.save(user);
        assertEquals(User.UserStatus.PENDING_VERIFICATION, savedUser.getStatus());

        savedUser.setStatus(User.UserStatus.ACTIVE);
        savedUser.setEmailVerified(true);
        savedUser.setEmailVerifiedAt(LocalDateTime.now());

        User updatedUser = userRepository.save(savedUser);
        assertEquals(User.UserStatus.ACTIVE, updatedUser.getStatus());
        assertTrue(updatedUser.getEmailVerified());
        assertNotNull(updatedUser.getEmailVerifiedAt());
    }

    @Test
    void testFailedLoginAttemptsTracking() {
        User user = User.builder()
                .email("login@test.com")
                .username("loginuser")
                .password("hashedPassword123")
                .firstName("Login")
                .lastName("User")
                .fullName("Login User")
                .role(User.UserRole.ANALYST)
                .status(User.UserStatus.ACTIVE)
                .emailVerified(true)
                .emailVerifiedAt(LocalDateTime.now())
                .organization(testOrganization)
                .failedLoginAttempts(0)
                .build();

        User savedUser = userRepository.save(user);
        assertEquals(0, savedUser.getFailedLoginAttempts());

        savedUser.setFailedLoginAttempts(3);
        savedUser.setAccountLockedUntil(LocalDateTime.now().plusMinutes(30));

        User lockedUser = userRepository.save(savedUser);
        assertEquals(3, lockedUser.getFailedLoginAttempts());
        assertNotNull(lockedUser.getAccountLockedUntil());
    }
}