package com.nemesys.auth.service;

import com.nemesys.auth.entity.UserCredential;
import com.nemesys.auth.entity.UserStatus;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private UserCredential testUser;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(
            "test-secret-key-for-testing-purposes-only-minimum-256-bits-required",
            10
        );

        testUser = new UserCredential();
        testUser.setUserId(UUID.randomUUID());
        testUser.setEmail("test@example.com");
        testUser.setPasswordHash("hashedpassword");
        testUser.setStatus(UserStatus.ACTIVE);
        testUser.setRoles("USER,ADMIN");
        testUser.setScopes("read,write");
    }

    @Test
    void generateAccessToken_CreatesValidToken() {
        String token = jwtService.generateAccessToken(testUser);

        assertNotNull(token);
        assertFalse(token.isEmpty());
    }

    @Test
    void validateToken_WithValidToken_ReturnsClaims() {
        String token = jwtService.generateAccessToken(testUser);

        Optional<Claims> claims = jwtService.validateToken(token);

        assertTrue(claims.isPresent());
        assertEquals(testUser.getUserId().toString(), claims.get().getSubject());
        assertEquals(testUser.getEmail(), claims.get().get("email"));
    }

    @Test
    void validateToken_WithInvalidToken_ReturnsEmpty() {
        Optional<Claims> claims = jwtService.validateToken("invalid-token");

        assertTrue(claims.isEmpty());
    }

    @Test
    void validateToken_ContainsRolesAndScopes() {
        String token = jwtService.generateAccessToken(testUser);

        Optional<Claims> claims = jwtService.validateToken(token);

        assertTrue(claims.isPresent());
        
        @SuppressWarnings("unchecked")
        List<String> roles = claims.get().get("roles", List.class);
        
        @SuppressWarnings("unchecked")
        List<String> scopes = claims.get().get("scopes", List.class);

        assertTrue(roles.contains("USER"));
        assertTrue(roles.contains("ADMIN"));
        assertTrue(scopes.contains("read"));
        assertTrue(scopes.contains("write"));
    }

    @Test
    void getAccessTokenTtlSeconds_ReturnsCorrectValue() {
        assertEquals(600, jwtService.getAccessTokenTtlSeconds());
    }
}
