package com.kyzx.examscopebackend.security;

import com.kyzx.examscopebackend.entity.AdminUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AdminTokenService {
    private final Map<String, AdminSession> sessions = new ConcurrentHashMap<>();
    private final long tokenTtlHours;

    public AdminTokenService(@Value("${examscope.auth.token-ttl-hours:12}") long tokenTtlHours) {
        this.tokenTtlHours = tokenTtlHours;
    }

    public String issue(AdminUser user) {
        String token = UUID.randomUUID().toString().replace("-", "");
        sessions.put(token, new AdminSession(
                user.getId(),
                user.getUsername(),
                user.getRole(),
                Instant.now().plus(tokenTtlHours, ChronoUnit.HOURS)
        ));
        return token;
    }

    public AdminSession verify(String rawHeader) {
        if (rawHeader == null || rawHeader.isBlank()) {
            return null;
        }
        String token = rawHeader.startsWith("Bearer ") ? rawHeader.substring(7) : rawHeader;
        AdminSession session = sessions.get(token);
        if (session == null || session.expired()) {
            sessions.remove(token);
            return null;
        }
        return session;
    }
}
