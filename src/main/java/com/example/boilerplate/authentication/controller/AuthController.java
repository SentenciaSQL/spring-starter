package com.example.boilerplate.authentication.controller;

import com.example.boilerplate.authentication.dto.ChangePasswordRequest;
import com.example.boilerplate.authentication.dto.CurrentUserResponse;
import com.example.boilerplate.authentication.dto.EmailRequest;
import com.example.boilerplate.authentication.dto.LoginRequest;
import com.example.boilerplate.authentication.dto.RefreshTokenRequest;
import com.example.boilerplate.authentication.dto.SessionResponse;
import com.example.boilerplate.authentication.dto.SetPasswordRequest;
import com.example.boilerplate.authentication.dto.TokenRequest;
import com.example.boilerplate.authentication.dto.TokenResponse;
import com.example.boilerplate.authentication.service.AccountActionService;
import com.example.boilerplate.authentication.service.AuthService;
import com.example.boilerplate.common.api.ApiPaths;
import com.example.boilerplate.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Authentication", description = "Sign-in, sessions and account recovery")
@RestController
@RequestMapping(ApiPaths.AUTH)
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final AccountActionService accountActionService;

    @Operation(summary = "Log in with email and password")
    @SecurityRequirements
    @PostMapping("/login")
    public ApiResponse<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success("Login successful", authService.login(request));
    }

    @Operation(summary = "Rotate a refresh token and obtain a new access token")
    @SecurityRequirements
    @PostMapping("/refresh")
    public ApiResponse<TokenResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ApiResponse.success("Token refreshed successfully", authService.refresh(request.refreshToken()));
    }

    @Operation(summary = "Log out of the current session")
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        authService.logout();
        return ApiResponse.message("Logged out successfully");
    }

    @Operation(summary = "Log out of all sessions")
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/logout-all")
    public ApiResponse<Void> logoutAll() {
        authService.logoutAll();
        return ApiResponse.message("Logged out from all devices");
    }

    @Operation(summary = "Get the current user's profile, roles and permissions")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/me")
    public ApiResponse<CurrentUserResponse> me() {
        return ApiResponse.success(authService.me());
    }

    @Operation(summary = "Request a password reset email")
    @SecurityRequirements
    @ResponseStatus(HttpStatus.ACCEPTED)
    @PostMapping("/forgot-password")
    public ApiResponse<Void> forgotPassword(@Valid @RequestBody EmailRequest request) {
        accountActionService.forgotPassword(request.email());
        return ApiResponse.message("If the account exists, a password reset email has been sent");
    }

    @Operation(summary = "Reset a password using an emailed token")
    @SecurityRequirements
    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody SetPasswordRequest request) {
        accountActionService.resetPassword(request.token(), request.newPassword());
        return ApiResponse.message("Password reset successfully");
    }

    @Operation(summary = "Change the current user's password")
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/change-password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        accountActionService.changePassword(request);
        return ApiResponse.message("Password changed successfully");
    }

    @Operation(summary = "Activate an account and set its initial password")
    @SecurityRequirements
    @PostMapping("/activate")
    public ApiResponse<Void> activate(@Valid @RequestBody SetPasswordRequest request) {
        accountActionService.activate(request.token(), request.newPassword());
        return ApiResponse.message("Account activated successfully");
    }

    @Operation(summary = "Verify an email address")
    @SecurityRequirements
    @PostMapping("/verify-email")
    public ApiResponse<Void> verifyEmail(@Valid @RequestBody TokenRequest request) {
        accountActionService.verifyEmail(request.token());
        return ApiResponse.message("Email verified successfully");
    }

    @Operation(summary = "Resend the activation or verification email")
    @SecurityRequirements
    @ResponseStatus(HttpStatus.ACCEPTED)
    @PostMapping("/resend-verification")
    public ApiResponse<Void> resendVerification(@Valid @RequestBody EmailRequest request) {
        accountActionService.resendVerification(request.email());
        return ApiResponse.message("If the account requires verification, an email has been sent");
    }

    @Operation(summary = "List the current user's active sessions")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/sessions")
    public ApiResponse<List<SessionResponse>> sessions() {
        return ApiResponse.success(authService.listSessions());
    }

    @Operation(summary = "Revoke one of the current user's sessions")
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/sessions/{id}")
    public ApiResponse<Void> revokeSession(@PathVariable UUID id) {
        authService.revokeSession(id);
        return ApiResponse.message("Session revoked successfully");
    }
}
