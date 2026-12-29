package com.example.boilerplate.authentication.controller;

import com.example.boilerplate.authentication.dto.SetupRequest;
import com.example.boilerplate.authentication.service.AdminBootstrapService;
import com.example.boilerplate.common.api.ApiPaths;
import com.example.boilerplate.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Setup", description = "One-time initial administrator setup")
@RestController
@RequiredArgsConstructor
public class SetupController {

    private final AdminBootstrapService adminBootstrapService;

    @Operation(summary = "Create the initial super administrator using the one-time setup token")
    @SecurityRequirements
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(ApiPaths.SETUP)
    public ApiResponse<Void> setup(@Valid @RequestBody SetupRequest request) {
        adminBootstrapService.completeSetup(request);
        return ApiResponse.message("Initial administrator created successfully");
    }
}
