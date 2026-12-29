package com.example.boilerplate.role.dto;

import jakarta.validation.constraints.Size;

public record RoleFilter(@Size(max = 100) String search, Boolean enabled) {
}
