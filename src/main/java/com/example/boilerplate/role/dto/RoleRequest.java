package com.example.boilerplate.role.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RoleRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 50)
        @Pattern(regexp = "^[A-Z][A-Z0-9_]*$", message = "must be upper snake case, e.g. SUPPORT_AGENT")
        String code,
        @Size(max = 500) String description,
        Boolean enabled) {

    public boolean enabledOr(boolean fallback) {
        return enabled == null ? fallback : enabled;
    }
}
