package com.example.boilerplate.authentication.dto;

import com.example.boilerplate.common.validation.ValidPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SetupRequest(
        @NotBlank @Size(max = 128) String setupToken,
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotNull @ValidPassword String password) {

    @Override
    public String toString() {
        return "SetupRequest[***]";
    }
}
