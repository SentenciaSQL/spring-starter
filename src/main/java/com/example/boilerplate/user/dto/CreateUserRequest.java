package com.example.boilerplate.user.dto;

import com.example.boilerplate.common.validation.ValidPassword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;

public record CreateUserRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @Schema(description = "Optional initial password. When omitted, the user receives an activation email.")
        @ValidPassword String password,
        @Schema(description = "Roles to assign. When omitted, the default role is assigned.")
        @Size(max = 50) Set<@NotNull UUID> roleIds) {

    @Override
    public String toString() {
        return "CreateUserRequest[name=" + name + ", email=" + email + ", password=***, roleIds=" + roleIds + "]";
    }
}
