package com.example.boilerplate.authentication.dto;

import com.example.boilerplate.common.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SetPasswordRequest(
        @NotBlank @Size(max = 128) String token,
        @NotNull @ValidPassword String newPassword) {

    @Override
    public String toString() {
        return "SetPasswordRequest[***]";
    }
}
