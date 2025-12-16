package com.nemesys.auth.exception;

import org.springframework.http.HttpStatus;

public class AuthException extends RuntimeException {
    private final HttpStatus status;

    public AuthException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static AuthException invalidCredentials() {
        return new AuthException("Invalid email or password", HttpStatus.UNAUTHORIZED);
    }

    public static AuthException userBlocked() {
        return new AuthException("User account is blocked", HttpStatus.FORBIDDEN);
    }

    public static AuthException invalidRefreshToken() {
        return new AuthException("Invalid or expired refresh token", HttpStatus.UNAUTHORIZED);
    }

    public static AuthException unauthorized() {
        return new AuthException("Unauthorized", HttpStatus.UNAUTHORIZED);
    }
}
