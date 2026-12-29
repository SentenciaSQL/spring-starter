package com.example.boilerplate.role.service;

import com.example.boilerplate.audit.entity.AuditEventType;
import com.example.boilerplate.audit.service.AuditEvent;
import com.example.boilerplate.audit.service.AuditService;
import com.example.boilerplate.authorization.service.PrivilegeGuard;
import com.example.boilerplate.common.api.PageResponse;
import com.example.boilerplate.common.persistence.PageRequests;
import com.example.boilerplate.common.persistence.Specifications;
import com.example.boilerplate.config.properties.AuthorizationProperties;
import com.example.boilerplate.config.properties.BootstrapProperties;
import com.example.boilerplate.exception.BadRequestException;
import com.example.boilerplate.exception.ConflictException;
import com.example.boilerplate.exception.ResourceNotFoundException;
import com.example.boilerplate.permission.dto.PermissionResponse;
import com.example.boilerplate.permission.entity.Permission;
import com.example.boilerplate.permission.mapper.PermissionMapper;
import com.example.boilerplate.permission.service.PermissionService;
import com.example.boilerplate.role.dto.RoleFilter;
import com.example.boilerplate.role.dto.RoleRequest;
import com.example.boilerplate.role.dto.RoleResponse;
import com.example.boilerplate.role.entity.Role;
import com.example.boilerplate.role.mapper.RoleMapper;
import com.example.boilerplate.role.repository.RoleRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class RoleService {

    private static final Set<String> SORTABLE = Set.of("name", "code", "enabled", "createdAt", "updatedAt");
    private static final String TARGET = "ROLE";

    private final RoleRepository repository;
    private final RoleMapper mapper;
    private final PermissionService permissionService;
    private final PermissionMapper permissionMapper;
    private final PrivilegeGuard privilegeGuard;
    private final AuditService auditService;
    private final AuthorizationProperties authorizationProperties;

    @Transactional(readOnly = true)
    public PageResponse<RoleResponse> search(RoleFilter filter, Pageable pageable) {
        var specification = Specifications.<Role>builder()
                .search(filter.search(), "name", "code", "description")
                .eq("enabled", filter.enabled())
                .build();
        return PageResponse.from(
                repository.findAll(specification, PageRequests.sanitize(pageable, SORTABLE)), mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public RoleResponse get(UUID id) {
        return mapper.toResponse(find(id));
    }

    public RoleResponse create(RoleRequest request) {
        String name = request.name().trim();
        ensureCodeAvailable(request.code());
        if (repository.existsByNameIgnoreCase(name)) {
            throw nameTaken();
        }
        Role role = repository.saveAndFlush(
                new Role(name, request.code(), request.description(), request.enabledOr(true)));
        audit(AuditEventType.ROLE_CREATED, role, "Created role " + role.getCode());
        return mapper.toResponse(role);
    }

    public RoleResponse update(UUID id, RoleRequest request) {
        Role role = findManageable(id);
        String name = request.name().trim();
        boolean enabled = request.enabledOr(role.isEnabled());
        if (!role.getCode().equals(request.code())) {
            if (role.isSystemRole()) {
                throw new ConflictException("SYSTEM_ROLE_PROTECTED", "The code of a system role cannot be changed");
            }
            ensureCodeAvailable(request.code());
        }
        if (!enabled && role.getCode().equals(authorizationProperties.defaultRole())) {
            throw new ConflictException("DEFAULT_ROLE_PROTECTED", "The default role cannot be disabled");
        }
        if (repository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw nameTaken();
        }
        String before = role.getCode() + " (enabled=" + role.isEnabled() + ")";
        role.update(name, request.code(), request.description(), enabled);
        repository.flush();
        audit(AuditEventType.ROLE_UPDATED, role,
                "Updated role " + before + " -> " + role.getCode() + " (enabled=" + enabled + ")");
        return mapper.toResponse(role);
    }

    public void delete(UUID id) {
        Role role = findManageable(id);
        if (role.isSystemRole()) {
            throw new ConflictException("SYSTEM_ROLE_PROTECTED", "System roles cannot be deleted");
        }
        if (repository.isAssigned(id)) {
            throw new ConflictException("ROLE_IN_USE", "The role is still assigned to one or more users");
        }
        repository.delete(role);
        audit(AuditEventType.ROLE_DELETED, role, "Deleted role " + role.getCode());
    }

    @Transactional(readOnly = true)
    public List<PermissionResponse> getPermissions(UUID id) {
        Role role = find(id);
        return permissionMapper.toSortedResponses(privilegeGuard.isSuperAdminRole(role.getCode())
                ? permissionService.findAll()
                : role.getPermissions());
    }

    public List<PermissionResponse> replacePermissions(UUID id, Set<UUID> permissionIds) {
        Role role = findManageable(id);
        List<Permission> permissions = permissionService.requireAllById(permissionIds);
        privilegeGuard.checkCanGrant(permissions.stream().map(Permission::getCode).toList());
        Set<String> before = role.permissionCodes();
        role.replacePermissions(permissions);
        Set<String> after = role.permissionCodes();
        if (!before.equals(after)) {
            audit(AuditEventType.ROLE_PERMISSIONS_CHANGED, role,
                    "Role " + role.getCode() + " permissions " + before + " -> " + after);
        }
        return permissionMapper.toSortedResponses(permissions);
    }

    /** Applies configured default permissions once per seeded role. */
    public void applyDefaultPermissions(BootstrapProperties bootstrap) {
        for (Role role : repository.findPendingDefaultsForUpdate()) {
            List<String> codes = bootstrap.defaultRolePermissions().getOrDefault(role.getCode(), List.of());
            List<Permission> defaults = privilegeGuard.isSuperAdminRole(role.getCode())
                    ? permissionService.findAll()
                    : permissionService.requireAllByCode(codes == null ? List.of() : codes);
            role.applyDefaults(defaults);
            log.info("Applied {} default permissions to role {}", defaults.size(), role.getCode());
        }
    }

    /** Loads roles for assignment, ensuring the caller is allowed to grant each of them. */
    @Transactional(readOnly = true)
    public List<Role> requireAssignable(Set<UUID> ids) {
        List<Role> roles = repository.findAllById(ids);
        if (roles.size() != ids.size()) {
            throw new BadRequestException("UNKNOWN_ROLE", "One or more roles do not exist");
        }
        for (Role role : roles) {
            privilegeGuard.checkCanManageRole(role.getCode(), role.permissionCodes());
            if (!role.isEnabled()) {
                throw new BadRequestException("ROLE_DISABLED", "Role " + role.getCode() + " is disabled");
            }
        }
        return roles;
    }

    @Transactional(readOnly = true)
    public Role requireDefaultRole() {
        Role role = requireByCode(authorizationProperties.defaultRole());
        privilegeGuard.checkCanManageRole(role.getCode(), role.permissionCodes());
        return role;
    }

    @Transactional(readOnly = true)
    public Role requireByCode(String code) {
        return repository.findByCode(code).orElseThrow(() -> new ResourceNotFoundException("Role", code));
    }

    /** Serializes changes that could remove the last active super administrator. */
    public void lockSuperAdminRole() {
        repository.findByCodeForUpdate(authorizationProperties.superAdminRole());
    }

    private Role find(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Role", id));
    }

    private Role findManageable(UUID id) {
        Role role = find(id);
        if (privilegeGuard.isSuperAdminRole(role.getCode())) {
            throw new ConflictException("SYSTEM_ROLE_PROTECTED", "The super administrator role cannot be modified");
        }
        privilegeGuard.checkCanManageRole(role.getCode(), role.permissionCodes());
        return role;
    }

    private void ensureCodeAvailable(String code) {
        if (repository.existsByCode(code) || privilegeGuard.isSuperAdminRole(code)) {
            throw new ConflictException("ROLE_CODE_TAKEN", "A role with this code already exists");
        }
    }

    private static ConflictException nameTaken() {
        return new ConflictException("ROLE_NAME_TAKEN", "A role with this name already exists");
    }

    private void audit(AuditEventType type, Role role, String details) {
        auditService.record(AuditEvent.success(type).targetType(TARGET).targetId(role.getId()).details(details).build());
    }
}
