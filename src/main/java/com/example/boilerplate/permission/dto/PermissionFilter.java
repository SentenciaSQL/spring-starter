package com.example.boilerplate.permission.dto;

import jakarta.validation.constraints.Size;

public record PermissionFilter(@Size(max = 100) String search, @Size(max = 50) String module) {
}
