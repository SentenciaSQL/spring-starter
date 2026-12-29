package com.example.boilerplate.permission.controller;

import com.example.boilerplate.common.api.ApiPaths;
import com.example.boilerplate.common.api.ApiResponse;
import com.example.boilerplate.common.api.PageResponse;
import com.example.boilerplate.permission.dto.PermissionFilter;
import com.example.boilerplate.permission.dto.PermissionModuleResponse;
import com.example.boilerplate.permission.dto.PermissionResponse;
import com.example.boilerplate.permission.service.PermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Permissions", description = "Permission catalog")
@RestController
@RequestMapping(ApiPaths.V1 + "/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionService permissionService;

    @Operation(summary = "List permissions")
    @PreAuthorize("hasAuthority('PERMISSION_READ')")
    @GetMapping
    public ApiResponse<PageResponse<PermissionResponse>> search(
            @ParameterObject @Valid PermissionFilter filter,
            @ParameterObject @PageableDefault(size = 50, sort = {"module", "code"}) Pageable pageable) {
        return ApiResponse.success(permissionService.search(filter, pageable));
    }

    @Operation(summary = "List permissions grouped by module")
    @PreAuthorize("hasAuthority('PERMISSION_READ')")
    @GetMapping("/modules")
    public ApiResponse<List<PermissionModuleResponse>> modules() {
        return ApiResponse.success(permissionService.listByModule());
    }

    @Operation(summary = "Get a permission")
    @PreAuthorize("hasAuthority('PERMISSION_READ')")
    @GetMapping("/{id}")
    public ApiResponse<PermissionResponse> get(@PathVariable UUID id) {
        return ApiResponse.success(permissionService.get(id));
    }
}
