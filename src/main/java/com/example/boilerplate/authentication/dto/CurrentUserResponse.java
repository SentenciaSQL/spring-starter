package com.example.boilerplate.authentication.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CurrentUserResponse(
        UUID id,
        String name,
        String email,
        boolean enabled,
        boolean emailVerified,
        Instant lastLogin,
        Instant createdAt,
        List<String> roles,
        List<String> permissions) {
}
