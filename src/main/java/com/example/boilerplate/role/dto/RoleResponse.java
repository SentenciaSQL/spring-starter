package com.example.boilerplate.role.dto;

import java.time.Instant;
import java.util.UUID;

public record RoleResponse(
        UUID id,
        String name,
        String code,
        String description,
        boolean enabled,
        boolean systemRole,
        Instant createdAt,
        Instant updatedAt) {
}
