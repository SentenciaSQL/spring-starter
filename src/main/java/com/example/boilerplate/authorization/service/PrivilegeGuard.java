package com.example.boilerplate.authorization.service;

import com.example.boilerplate.authorization.repository.AuthorizationRepository;
import com.example.boilerplate.config.properties.AuthorizationProperties;
import com.example.boilerplate.exception.ForbiddenException;
import com.example.boilerplate.security.context.AuthenticatedUser;
import com.example.boilerplate.security.context.CurrentUserProvider;
import java.util.Collection;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Prevents privilege escalation: a caller may only grant permissions they hold and may only
 * manage users and roles whose privileges do not exceed their own.
 */
@Service
@RequiredArgsConstructor
public class PrivilegeGuard {

    private final CurrentUserProvider currentUserProvider;
    private final AuthorizationRepository repository;
    private final AuthorizationProperties properties;

    public boolean isSuperAdminRole(String roleCode) {
        return properties.superAdminRole().equals(roleCode);
    }

    public void requirePermission(String permission) {
        if (!currentUserProvider.require().hasPermission(permission)) {
            throw denied("Missing required permission: " + permission);
        }
    }

    public void checkCanGrant(Collection<String> permissionCodes) {
        AuthenticatedUser caller = currentUserProvider.require();
        if (!caller.superAdmin() && !caller.permissions().containsAll(permissionCodes)) {
            throw denied("You cannot grant or manage permissions you do not hold");
        }
    }

    public void checkCanManageRole(String roleCode, Collection<String> permissionCodes) {
        if (isSuperAdminRole(roleCode) && !currentUserProvider.require().superAdmin()) {
            throw denied("Only a super administrator can manage this role");
        }
        checkCanGrant(permissionCodes);
    }

    public void checkCanManageUser(UUID targetUserId) {
        AuthenticatedUser caller = currentUserProvider.require();
        if (caller.superAdmin()) {
            return;
        }
        if (repository.findAssignedRoleCodes(targetUserId).contains(properties.superAdminRole())
                || !caller.permissions().containsAll(repository.findAssignedPermissionCodes(targetUserId))) {
            throw denied("You cannot manage a user with privileges you do not hold");
        }
    }

    private static ForbiddenException denied(String message) {
        return new ForbiddenException("PRIVILEGE_ESCALATION_DENIED", message);
    }
}
