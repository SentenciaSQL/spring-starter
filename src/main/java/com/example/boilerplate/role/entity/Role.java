package com.example.boilerplate.role.entity;

import com.example.boilerplate.common.persistence.AuditableEntity;
import com.example.boilerplate.permission.entity.Permission;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "roles")
public class Role extends AuditableEntity {

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "system_role", nullable = false, updatable = false)
    private boolean systemRole;

    @Column(name = "defaults_applied", nullable = false)
    private boolean defaultsApplied = true;

    @ManyToMany
    @BatchSize(size = 50)
    @JoinTable(name = "role_permissions",
            joinColumns = @JoinColumn(name = "role_id"),
            inverseJoinColumns = @JoinColumn(name = "permission_id"))
    private Set<Permission> permissions = new HashSet<>();

    public Role(String name, String code, String description, boolean enabled) {
        update(name, code, description, enabled);
    }

    public void update(String name, String code, String description, boolean enabled) {
        this.name = name;
        this.code = code;
        this.description = description;
        this.enabled = enabled;
    }

    public void replacePermissions(Collection<Permission> newPermissions) {
        permissions.clear();
        permissions.addAll(newPermissions);
        markModified();
    }

    public void applyDefaults(Collection<Permission> defaults) {
        permissions.addAll(defaults);
        defaultsApplied = true;
    }

    public Set<String> permissionCodes() {
        return permissions.stream().map(Permission::getCode).collect(Collectors.toCollection(TreeSet::new));
    }
}
