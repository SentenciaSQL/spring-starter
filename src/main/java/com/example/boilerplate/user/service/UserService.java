package com.example.boilerplate.user.service;

import com.example.boilerplate.audit.entity.AuditEventType;
import com.example.boilerplate.audit.service.AuditEvent;
import com.example.boilerplate.audit.service.AuditService;
import com.example.boilerplate.authorization.service.PrivilegeGuard;
import com.example.boilerplate.common.api.PageResponse;
import com.example.boilerplate.common.persistence.PageRequests;
import com.example.boilerplate.common.persistence.Specifications;
import com.example.boilerplate.common.util.Texts;
import com.example.boilerplate.config.properties.AuthorizationProperties;
import com.example.boilerplate.exception.BadRequestException;
import com.example.boilerplate.exception.ConflictException;
import com.example.boilerplate.exception.ResourceNotFoundException;
import com.example.boilerplate.role.entity.Role;
import com.example.boilerplate.role.service.RoleService;
import com.example.boilerplate.security.context.CurrentUserProvider;
import com.example.boilerplate.user.dto.CreateUserRequest;
import com.example.boilerplate.user.dto.UpdateUserRequest;
import com.example.boilerplate.user.dto.UpdateUserStatusRequest;
import com.example.boilerplate.user.dto.UserFilter;
import com.example.boilerplate.user.dto.UserResponse;
import com.example.boilerplate.user.entity.User;
import com.example.boilerplate.user.mapper.UserMapper;
import com.example.boilerplate.user.repository.UserRepository;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Subquery;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private static final Set<String> SORTABLE =
            Set.of("name", "email", "enabled", "emailVerified", "lastLogin", "createdAt", "updatedAt");
    private static final String ASSIGN_ROLES = "USER_ASSIGN_ROLES";

    private final UserRepository repository;
    private final UserMapper mapper;
    private final RoleService roleService;
    private final PrivilegeGuard privilegeGuard;
    private final CurrentUserProvider currentUserProvider;
    private final UserAccountLifecycle lifecycle;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final AuthorizationProperties authorizationProperties;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> search(UserFilter filter, Pageable pageable) {
        var specifications = Specifications.<User>builder()
                .search(filter.search(), "name", "email")
                .eq("enabled", filter.enabled())
                .eq("emailVerified", filter.emailVerified());
        if (filter.locked() != null) {
            Instant now = clock.instant();
            specifications.and((root, query, cb) -> {
                Predicate locked = cb.and(
                        cb.isFalse(root.get("accountNonLocked")),
                        cb.or(cb.isNull(root.get("lockedUntil")),
                                cb.greaterThan(root.<Instant>get("lockedUntil"), now)));
                return filter.locked() ? locked : cb.not(locked);
            });
        }
        if (Texts.hasText(filter.role())) {
            specifications.and((root, query, cb) -> {
                Subquery<UUID> subquery = query.subquery(UUID.class);
                var subRoot = subquery.from(User.class);
                Join<User, Role> role = subRoot.join("roles");
                subquery.select(subRoot.<UUID>get("id")).where(cb.equal(role.get("code"), filter.role()));
                return root.get("id").in(subquery);
            });
        }
        return PageResponse.from(
                repository.findAll(specifications.build(), PageRequests.sanitize(pageable, SORTABLE)),
                mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public UserResponse get(UUID id) {
        return repository.findById(id).map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    public UserResponse create(CreateUserRequest request) {
        String email = Texts.normalizeEmail(request.email());
        List<Role> roles;
        if (request.roleIds() == null) {
            roles = List.of(roleService.requireDefaultRole());
        } else {
            privilegeGuard.requirePermission(ASSIGN_ROLES);
            roles = roleService.requireAssignable(request.roleIds());
        }
        ensureEmailAvailable(email);
        String hash = request.password() == null ? null : passwordEncoder.encode(request.password());
        User user = new User(request.name().trim(), email, hash);
        user.replaceRoles(roles);
        repository.saveAndFlush(user);
        lifecycle.sendOnboarding(user);
        audit(AuditEventType.USER_CREATED, user, "Created user with roles " + user.roleCodes());
        return mapper.toResponse(user);
    }

    /** Creates the initial super administrator. Only for use by the bootstrap process. */
    public User provisionSuperAdmin(String name, String rawEmail, String rawPassword) {
        String email = Texts.normalizeEmail(rawEmail);
        ensureEmailAvailable(email);
        User user = new User(name.trim(), email, passwordEncoder.encode(rawPassword));
        user.verifyEmail();
        user.replaceRoles(List.of(roleService.requireByCode(authorizationProperties.superAdminRole())));
        repository.saveAndFlush(user);
        auditService.record(AuditEvent.success(AuditEventType.ADMIN_PROVISIONED)
                .actorId(user.getId()).actorEmail(user.getEmail())
                .targetType("USER").targetId(user.getId())
                .details("Initial super administrator provisioned").build());
        return user;
    }

    @Transactional(readOnly = true)
    public boolean superAdminExists() {
        return repository.existsByRoleCode(authorizationProperties.superAdminRole());
    }

    public UserResponse update(UUID id, UpdateUserRequest request) {
        User user = findManageable(id);
        String email = Texts.normalizeEmail(request.email());
        user.rename(request.name().trim());
        boolean emailChanged = !user.getEmail().equals(email);
        if (emailChanged) {
            ensureEmailAvailable(email);
            user.changeEmail(email);
            lifecycle.invalidatePendingLinks(id);
            lifecycle.revokeAccess(id, "EMAIL_CHANGED");
            lifecycle.sendOnboarding(user);
        }
        if (request.roleIds() != null) {
            changeRoles(user, request.roleIds());
        }
        repository.flush();
        audit(AuditEventType.USER_UPDATED, user, emailChanged ? "Updated profile and email" : "Updated profile");
        return mapper.toResponse(user);
    }

    public UserResponse updateStatus(UUID id, UpdateUserStatusRequest request) {
        if (request.enabled() == null && request.locked() == null) {
            throw new BadRequestException("EMPTY_UPDATE", "Provide at least one of 'enabled' or 'locked'");
        }
        User user = findManageable(id);
        boolean restricting = Boolean.FALSE.equals(request.enabled()) || Boolean.TRUE.equals(request.locked());
        if (restricting) {
            ensureCanRemoveAccess(user);
        }
        if (request.enabled() != null) {
            user.setEnabled(request.enabled());
        }
        if (Boolean.TRUE.equals(request.locked())) {
            user.lock(null);
        } else if (Boolean.FALSE.equals(request.locked())) {
            user.unlock();
        }
        if (restricting) {
            lifecycle.revokeAccess(id, "ACCOUNT_RESTRICTED");
        }
        repository.flush();
        audit(AuditEventType.USER_STATUS_CHANGED, user,
                "enabled=" + user.isEnabled() + ", locked=" + user.isLocked(clock.instant()));
        return mapper.toResponse(user);
    }

    public void delete(UUID id) {
        User user = findManageable(id);
        ensureCanRemoveAccess(user);
        lifecycle.revokeAccess(id, "ACCOUNT_DELETED");
        lifecycle.invalidatePendingLinks(id);
        user.softDelete(clock.instant());
        audit(AuditEventType.USER_DELETED, user, "Deleted user " + user.getEmail());
    }

    private void changeRoles(User user, Set<UUID> requestedIds) {
        Set<UUID> currentIds = user.getRoles().stream().map(Role::getId).collect(Collectors.toSet());
        if (currentIds.equals(requestedIds)) {
            return;
        }
        privilegeGuard.requirePermission(ASSIGN_ROLES);
        // Only newly added roles are validated, so an already assigned disabled role can be kept.
        List<Role> roles = new ArrayList<>(user.getRoles().stream()
                .filter(role -> requestedIds.contains(role.getId())).toList());
        roles.addAll(roleService.requireAssignable(requestedIds.stream()
                .filter(roleId -> !currentIds.contains(roleId)).collect(Collectors.toSet())));
        String superAdmin = authorizationProperties.superAdminRole();
        if (user.hasRole(superAdmin) && roles.stream().noneMatch(role -> role.getCode().equals(superAdmin))) {
            ensureAnotherSuperAdmin(user);
        }
        Set<String> before = user.roleCodes();
        user.replaceRoles(roles);
        audit(AuditEventType.USER_ROLES_CHANGED, user, "Roles " + before + " -> " + user.roleCodes());
    }

    private User findManageable(UUID id) {
        // Global lock order: super admin role row, then user row.
        roleService.lockSuperAdminRole();
        User user = repository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
        privilegeGuard.checkCanManageUser(id);
        return user;
    }

    private void ensureCanRemoveAccess(User user) {
        if (user.getId().equals(currentUserProvider.require().userId())) {
            throw new ConflictException("SELF_ACTION_FORBIDDEN", "You cannot disable, lock or delete your own account");
        }
        if (user.hasRole(authorizationProperties.superAdminRole())) {
            ensureAnotherSuperAdmin(user);
        }
    }

    private void ensureAnotherSuperAdmin(User user) {
        if (repository.countOtherActiveWithRole(
                authorizationProperties.superAdminRole(), user.getId(), clock.instant()) == 0) {
            throw new ConflictException("LAST_SUPER_ADMIN", "At least one active super administrator is required");
        }
    }

    private void ensureEmailAvailable(String email) {
        if (repository.existsByEmail(email)) {
            throw new ConflictException("EMAIL_TAKEN", "A user with this email already exists");
        }
    }

    private void audit(AuditEventType type, User user, String details) {
        auditService.record(AuditEvent.success(type).targetType("USER").targetId(user.getId()).details(details).build());
    }
}
