package com.example.boilerplate.user.controller;

import com.example.boilerplate.common.api.ApiPaths;
import com.example.boilerplate.common.api.ApiResponse;
import com.example.boilerplate.common.api.PageResponse;
import com.example.boilerplate.user.dto.CreateUserRequest;
import com.example.boilerplate.user.dto.UpdateUserRequest;
import com.example.boilerplate.user.dto.UpdateUserStatusRequest;
import com.example.boilerplate.user.dto.UserFilter;
import com.example.boilerplate.user.dto.UserResponse;
import com.example.boilerplate.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Users", description = "User management")
@RestController
@RequestMapping(ApiPaths.V1 + "/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "Create a user")
    @PreAuthorize("hasAuthority('USER_CREATE')")
    @PostMapping
    public ResponseEntity<ApiResponse<UserResponse>> create(@Valid @RequestBody CreateUserRequest request) {
        UserResponse user = userService.create(request);
        return ResponseEntity.created(URI.create(ApiPaths.V1 + "/users/" + user.id()))
                .body(ApiResponse.success("User created successfully", user));
    }

    @Operation(summary = "Search users")
    @PreAuthorize("hasAuthority('USER_READ')")
    @GetMapping
    public ApiResponse<PageResponse<UserResponse>> search(
            @ParameterObject @Valid UserFilter filter,
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ApiResponse.success(userService.search(filter, pageable));
    }

    @Operation(summary = "Get a user")
    @PreAuthorize("hasAuthority('USER_READ')")
    @GetMapping("/{id}")
    public ApiResponse<UserResponse> get(@PathVariable UUID id) {
        return ApiResponse.success(userService.get(id));
    }

    @Operation(summary = "Update a user")
    @PreAuthorize("hasAuthority('USER_UPDATE')")
    @PutMapping("/{id}")
    public ApiResponse<UserResponse> update(@PathVariable UUID id, @Valid @RequestBody UpdateUserRequest request) {
        return ApiResponse.success("User updated successfully", userService.update(id, request));
    }

    @Operation(summary = "Enable, disable, lock or unlock a user")
    @PreAuthorize("hasAuthority('USER_UPDATE')")
    @PatchMapping("/{id}/status")
    public ApiResponse<UserResponse> updateStatus(
            @PathVariable UUID id, @Valid @RequestBody UpdateUserStatusRequest request) {
        return ApiResponse.success("User status updated successfully", userService.updateStatus(id, request));
    }

    @Operation(summary = "Delete a user")
    @PreAuthorize("hasAuthority('USER_DELETE')")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable UUID id) {
        userService.delete(id);
        return ApiResponse.message("User deleted successfully");
    }
}
