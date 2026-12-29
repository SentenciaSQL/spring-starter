package com.example.boilerplate.user.dto;

import com.example.boilerplate.role.dto.RoleSummary;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String name,
        String email,
        boolean enabled,
        boolean accountNonLocked,
        boolean emailVerified,
        boolean activated,
        Instant lockedUntil,
        Instant lastLogin,
        List<RoleSummary> roles,
        Instant createdAt,
        Instant updatedAt) {
}
