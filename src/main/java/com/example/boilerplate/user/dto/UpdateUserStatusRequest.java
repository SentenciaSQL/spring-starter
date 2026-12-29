package com.example.boilerplate.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record UpdateUserStatusRequest(
        Boolean enabled,
        @Schema(description = "true locks the account indefinitely; false unlocks it") Boolean locked) {
}
