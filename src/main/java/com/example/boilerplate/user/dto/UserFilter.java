package com.example.boilerplate.user.dto;

import jakarta.validation.constraints.Size;

public record UserFilter(
        @Size(max = 100) String search,
        Boolean enabled,
        Boolean locked,
        Boolean emailVerified,
        @Size(max = 50) String role) {
}
