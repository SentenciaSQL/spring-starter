package com.example.boilerplate.authorization.repository;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Read-only queries on the RBAC tables. Using SQL keeps the per-request lookup cheap and lets the
 * user and role modules depend on authorization without a circular dependency.
 */
@Repository
@RequiredArgsConstructor
public class AuthorizationRepository {

    private final JdbcClient jdbc;

    public Set<String> findEnabledRoleCodes(UUID userId) {
        return new HashSet<>(jdbc.sql("""
                SELECT r.code FROM user_roles ur
                JOIN roles r ON r.id = ur.role_id
                WHERE ur.user_id = :userId AND r.enabled
                """).param("userId", userId).query(String.class).list());
    }

    public Set<String> findGrantedPermissionCodes(UUID userId) {
        return new HashSet<>(jdbc.sql("""
                SELECT DISTINCT p.code FROM user_roles ur
                JOIN roles r ON r.id = ur.role_id
                JOIN role_permissions rp ON rp.role_id = r.id
                JOIN permissions p ON p.id = rp.permission_id
                WHERE ur.user_id = :userId AND r.enabled
                """).param("userId", userId).query(String.class).list());
    }

    public Set<String> findAllPermissionCodes() {
        return new HashSet<>(jdbc.sql("SELECT code FROM permissions").query(String.class).list());
    }

    /** Includes disabled roles so that latent privileges are also protected. */
    public Set<String> findAssignedRoleCodes(UUID userId) {
        return new HashSet<>(jdbc.sql("""
                SELECT r.code FROM user_roles ur
                JOIN roles r ON r.id = ur.role_id
                WHERE ur.user_id = :userId
                """).param("userId", userId).query(String.class).list());
    }

    public Set<String> findAssignedPermissionCodes(UUID userId) {
        return new HashSet<>(jdbc.sql("""
                SELECT DISTINCT p.code FROM user_roles ur
                JOIN role_permissions rp ON rp.role_id = ur.role_id
                JOIN permissions p ON p.id = rp.permission_id
                WHERE ur.user_id = :userId
                """).param("userId", userId).query(String.class).list());
    }
}
