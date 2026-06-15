package com.kyzx.examscopebackend.security;

import java.time.Instant;

public record AdminSession(Long adminId, String username, String role, Instant expiresAt) {
    public boolean expired() {
        return expiresAt.isBefore(Instant.now());
    }
}
