package com.example.boilerplate.permission.dto;

import java.time.Instant;
import java.util.UUID;

public record PermissionResponse(UUID id, String name, String code, String description, String module, Instant createdAt) {
}
