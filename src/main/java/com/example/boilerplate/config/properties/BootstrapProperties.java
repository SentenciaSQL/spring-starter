package com.example.boilerplate.config.properties;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param defaultRolePermissions permission codes granted once to each seeded role
 */
@Validated
@ConfigurationProperties(prefix = "app.bootstrap")
public record BootstrapProperties(
        @Valid @NotNull Admin admin,
        boolean setupEnabled,
        Map<String, List<String>> defaultRolePermissions) {

    public BootstrapProperties {
        defaultRolePermissions = defaultRolePermissions == null ? Map.of() : defaultRolePermissions;
    }

    public record Admin(String name, String email, String password) {

        @Override
        public String toString() {
            return "Admin[name=" + name + ", email=" + email + ", password=***]";
        }
    }
}
