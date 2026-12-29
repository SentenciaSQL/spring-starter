package com.example.boilerplate.permission.dto;

import java.util.List;

public record PermissionModuleResponse(String module, List<PermissionResponse> permissions) {
}
