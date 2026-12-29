package com.example.boilerplate.role.controller;

import com.example.boilerplate.common.api.ApiPaths;
import com.example.boilerplate.common.api.ApiResponse;
import com.example.boilerplate.common.api.PageResponse;
import com.example.boilerplate.permission.dto.PermissionResponse;
import com.example.boilerplate.role.dto.RoleFilter;
import com.example.boilerplate.role.dto.RoleRequest;
import com.example.boilerplate.role.dto.RoleResponse;
import com.example.boilerplate.role.dto.UpdateRolePermissionsRequest;
import com.example.boilerplate.role.service.RoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Roles", description = "Role management")
@RestController
@RequestMapping(ApiPaths.V1 + "/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    @Operation(summary = "Create a role")
    @PreAuthorize("hasAuthority('ROLE_CREATE')")
    @PostMapping
    public ResponseEntity<ApiResponse<RoleResponse>> create(@Valid @RequestBody RoleRequest request) {
        RoleResponse role = roleService.create(request);
        return ResponseEntity.created(URI.create(ApiPaths.V1 + "/roles/" + role.id()))
                .body(ApiResponse.success("Role created successfully", role));
    }

    @Operation(summary = "List roles")
    @PreAuthorize("hasAuthority('ROLE_READ')")
    @GetMapping
    public ApiResponse<PageResponse<RoleResponse>> search(
            @ParameterObject @Valid RoleFilter filter,
            @ParameterObject @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ApiResponse.success(roleService.search(filter, pageable));
    }

    @Operation(summary = "Get a role")
    @PreAuthorize("hasAuthority('ROLE_READ')")
    @GetMapping("/{id}")
    public ApiResponse<RoleResponse> get(@PathVariable UUID id) {
        return ApiResponse.success(roleService.get(id));
    }

    @Operation(summary = "Update a role")
    @PreAuthorize("hasAuthority('ROLE_UPDATE')")
    @PutMapping("/{id}")
    public ApiResponse<RoleResponse> update(@PathVariable UUID id, @Valid @RequestBody RoleRequest request) {
        return ApiResponse.success("Role updated successfully", roleService.update(id, request));
    }

    @Operation(summary = "Delete a role")
    @PreAuthorize("hasAuthority('ROLE_DELETE')")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable UUID id) {
        roleService.delete(id);
        return ApiResponse.message("Role deleted successfully");
    }

    @Operation(summary = "Get the permissions of a role")
    @PreAuthorize("hasAuthority('ROLE_READ')")
    @GetMapping("/{id}/permissions")
    public ApiResponse<List<PermissionResponse>> getPermissions(@PathVariable UUID id) {
        return ApiResponse.success(roleService.getPermissions(id));
    }

    @Operation(summary = "Replace the permissions of a role")
    @PreAuthorize("hasAuthority('ROLE_UPDATE')")
    @PutMapping("/{id}/permissions")
    public ApiResponse<List<PermissionResponse>> replacePermissions(
            @PathVariable UUID id, @Valid @RequestBody UpdateRolePermissionsRequest request) {
        return ApiResponse.success("Role permissions updated successfully",
                roleService.replacePermissions(id, request.permissionIds()));
    }
}
