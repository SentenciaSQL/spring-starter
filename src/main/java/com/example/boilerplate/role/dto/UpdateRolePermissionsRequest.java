package com.example.boilerplate.role.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;

public record UpdateRolePermissionsRequest(@NotNull @Size(max = 1000) Set<@NotNull UUID> permissionIds) {
}
