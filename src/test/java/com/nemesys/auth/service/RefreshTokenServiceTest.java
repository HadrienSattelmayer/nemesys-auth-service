package com.nemesys.auth.service;

import com.nemesys.auth.entity.RefreshToken;
import com.nemesys.auth.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private RefreshTokenService refreshTokenService;

    private UUID testUserId;

    @BeforeEach
    void setUp() {
        refreshTokenService = new RefreshTokenService(refreshTokenRepository, 15);
        testUserId = UUID.randomUUID();
    }

    @Test
    void createRefreshToken_SavesHashedToken() {
        when(refreshTokenRepository.save(any(RefreshToken.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        String rawToken = refreshTokenService.createRefreshToken(testUserId);

        assertNotNull(rawToken);
        assertFalse(rawToken.isEmpty());

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());

        RefreshToken savedToken = captor.getValue();
        assertEquals(testUserId, savedToken.getUserId());
        assertNotNull(savedToken.getTokenHash());
        assertNotEquals(rawToken, savedToken.getTokenHash());
        assertNotNull(savedToken.getExpiresAt());
    }

    @Test
    void validateAndRotate_WithValidToken_ReturnsToken() {
        RefreshToken storedToken = new RefreshToken();
        storedToken.setId(UUID.randomUUID());
        storedToken.setUserId(testUserId);
        storedToken.setExpiresAt(Instant.now().plus(1, ChronoUnit.DAYS));

        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(storedToken));

        String rawToken = "test-raw-token";
        Optional<RefreshToken> result = refreshTokenService.validateAndRotate(rawToken);

        assertTrue(result.isPresent());
        assertEquals(storedToken.getId(), result.get().getId());
    }

    @Test
    void validateAndRotate_WithExpiredToken_ReturnsEmpty() {
        RefreshToken storedToken = new RefreshToken();
        storedToken.setId(UUID.randomUUID());
        storedToken.setUserId(testUserId);
        storedToken.setExpiresAt(Instant.now().minus(1, ChronoUnit.DAYS));

        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(storedToken));

        String rawToken = "test-raw-token";
        Optional<RefreshToken> result = refreshTokenService.validateAndRotate(rawToken);

        assertTrue(result.isEmpty());
    }

    @Test
    void validateAndRotate_WithRevokedToken_ReturnsEmpty() {
        RefreshToken storedToken = new RefreshToken();
        storedToken.setId(UUID.randomUUID());
        storedToken.setUserId(testUserId);
        storedToken.setExpiresAt(Instant.now().plus(1, ChronoUnit.DAYS));
        storedToken.setRevokedAt(Instant.now());

        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(storedToken));

        String rawToken = "test-raw-token";
        Optional<RefreshToken> result = refreshTokenService.validateAndRotate(rawToken);

        assertTrue(result.isEmpty());
    }

    @Test
    void validateAndRotate_WithNonExistentToken_ReturnsEmpty() {
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.empty());

        String rawToken = "non-existent-token";
        Optional<RefreshToken> result = refreshTokenService.validateAndRotate(rawToken);

        assertTrue(result.isEmpty());
    }

    @Test
    void revokeToken_SetsRevokedAt() {
        RefreshToken storedToken = new RefreshToken();
        storedToken.setId(UUID.randomUUID());
        storedToken.setUserId(testUserId);
        storedToken.setExpiresAt(Instant.now().plus(1, ChronoUnit.DAYS));

        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(storedToken));
        when(refreshTokenRepository.save(any(RefreshToken.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        String rawToken = "test-raw-token";
        refreshTokenService.revokeToken(rawToken);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());

        RefreshToken savedToken = captor.getValue();
        assertNotNull(savedToken.getRevokedAt());
    }

    @Test
    void revokeToken_AlreadyRevoked_DoesNotUpdate() {
        RefreshToken storedToken = new RefreshToken();
        storedToken.setId(UUID.randomUUID());
        storedToken.setUserId(testUserId);
        storedToken.setExpiresAt(Instant.now().plus(1, ChronoUnit.DAYS));
        storedToken.setRevokedAt(Instant.now().minus(1, ChronoUnit.HOURS));

        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(storedToken));

        String rawToken = "test-raw-token";
        refreshTokenService.revokeToken(rawToken);

        verify(refreshTokenRepository, never()).save(any());
    }
}
