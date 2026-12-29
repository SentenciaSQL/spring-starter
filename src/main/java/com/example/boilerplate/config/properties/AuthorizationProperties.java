package com.example.boilerplate.config.properties;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param superAdminRole role code that implicitly holds every permission
 * @param defaultRole role code assigned to new users when none is specified
 * @param rolePrefix prefix for role authorities; must not collide with permission codes
 */
@Validated
@ConfigurationProperties(prefix = "app.authorization")
public record AuthorizationProperties(
        @NotBlank String superAdminRole,
        @NotBlank String defaultRole,
        @NotBlank String rolePrefix) {
}
