package com.example.boilerplate.audit.controller;

import com.example.boilerplate.audit.dto.AuditLogFilter;
import com.example.boilerplate.audit.dto.AuditLogResponse;
import com.example.boilerplate.audit.service.AuditQueryService;
import com.example.boilerplate.common.api.ApiPaths;
import com.example.boilerplate.common.api.ApiResponse;
import com.example.boilerplate.common.api.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Audit", description = "Security audit trail")
@RestController
@RequestMapping(ApiPaths.V1 + "/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditQueryService auditQueryService;

    @Operation(summary = "Search audit logs")
    @PreAuthorize("hasAuthority('AUDIT_READ')")
    @GetMapping
    public ApiResponse<PageResponse<AuditLogResponse>> search(
            @ParameterObject @Valid AuditLogFilter filter,
            @ParameterObject @PageableDefault(size = 20, sort = "occurredAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ApiResponse.success(auditQueryService.search(filter, pageable));
    }
}
