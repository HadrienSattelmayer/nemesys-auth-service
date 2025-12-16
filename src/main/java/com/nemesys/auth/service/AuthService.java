package com.nemesys.auth.service;

import com.nemesys.auth.dto.IntrospectResponse;
import com.nemesys.auth.dto.TokenResponse;
import com.nemesys.auth.entity.RefreshToken;
import com.nemesys.auth.entity.UserCredential;
import com.nemesys.auth.entity.UserStatus;
import com.nemesys.auth.exception.AuthException;
import com.nemesys.auth.repository.UserCredentialRepository;
import io.jsonwebtoken.Claims;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private final UserCredentialRepository userCredentialRepository;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            UserCredentialRepository userCredentialRepository,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            PasswordEncoder passwordEncoder) {
        this.userCredentialRepository = userCredentialRepository;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public TokenResponse login(String email, String password) {
        UserCredential user = userCredentialRepository.findByEmail(email)
                .orElseThrow(AuthException::invalidCredentials);

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw AuthException.invalidCredentials();
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw AuthException.userBlocked();
        }

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = refreshTokenService.createRefreshToken(user.getUserId());
        long expiresIn = jwtService.getAccessTokenTtlSeconds();

        return new TokenResponse(accessToken, refreshToken, expiresIn);
    }

    @Transactional
    public TokenResponse refresh(String rawRefreshToken) {
        Optional<RefreshToken> optionalToken = refreshTokenService.validateAndRotate(rawRefreshToken);
        
        if (optionalToken.isEmpty()) {
            throw AuthException.invalidRefreshToken();
        }

        RefreshToken token = optionalToken.get();
        UserCredential user = userCredentialRepository.findById(token.getUserId())
                .orElseThrow(AuthException::invalidRefreshToken);

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw AuthException.userBlocked();
        }

        String newRefreshToken = refreshTokenService.rotateToken(token);
        String accessToken = jwtService.generateAccessToken(user);
        long expiresIn = jwtService.getAccessTokenTtlSeconds();

        return new TokenResponse(accessToken, newRefreshToken, expiresIn);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenService.revokeToken(rawRefreshToken);
    }

    public IntrospectResponse introspect(String accessToken) {
        Optional<Claims> optionalClaims = jwtService.validateToken(accessToken);
        
        if (optionalClaims.isEmpty()) {
            return IntrospectResponse.inactive();
        }

        Claims claims = optionalClaims.get();
        String userId = claims.getSubject();
        
        @SuppressWarnings("unchecked")
        List<String> roles = claims.get("roles", List.class);
        
        @SuppressWarnings("unchecked")
        List<String> scopes = claims.get("scopes", List.class);
        
        Long exp = claims.getExpiration().getTime() / 1000;

        return new IntrospectResponse(true, userId, roles, scopes, exp);
    }
}
