package com.example.boilerplate.user.entity;

import com.example.boilerplate.common.persistence.AuditableEntity;
import com.example.boilerplate.role.entity.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.SQLRestriction;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "users")
@SQLRestriction("deleted_at IS NULL")
public class User extends AuditableEntity {

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 254)
    private String email;

    /** Password hash; {@code null} until the account is activated. */
    @Column(length = 100)
    private String password;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "account_non_locked", nullable = false)
    private boolean accountNonLocked = true;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "last_login")
    private Instant lastLogin;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @ManyToMany
    @BatchSize(size = 50)
    @JoinTable(name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<Role> roles = new HashSet<>();

    public User(String name, String email, String passwordHash) {
        this.name = name;
        this.email = email;
        this.password = passwordHash;
    }

    public boolean isActivated() {
        return password != null;
    }

    public boolean isLocked(Instant now) {
        return !accountNonLocked && (lockedUntil == null || lockedUntil.isAfter(now));
    }

    public void rename(String newName) {
        this.name = newName;
    }

    public void changeEmail(String newEmail) {
        this.email = newEmail;
        this.emailVerified = false;
    }

    public void changePassword(String passwordHash) {
        this.password = passwordHash;
    }

    public void verifyEmail() {
        this.emailVerified = true;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void recordFailedLogin() {
        failedLoginAttempts++;
    }

    public void lock(Instant until) {
        accountNonLocked = false;
        lockedUntil = until;
    }

    public void unlock() {
        accountNonLocked = true;
        lockedUntil = null;
        failedLoginAttempts = 0;
    }

    public void recordSuccessfulLogin(Instant now) {
        unlock();
        lastLogin = now;
    }

    public void replaceRoles(Collection<Role> newRoles) {
        roles.clear();
        roles.addAll(newRoles);
        markModified();
    }

    public void softDelete(Instant now) {
        deletedAt = now;
        enabled = false;
        roles.clear();
    }

    public boolean hasRole(String code) {
        return roles.stream().anyMatch(role -> role.getCode().equals(code));
    }

    public Set<String> roleCodes() {
        return roles.stream().map(Role::getCode).collect(Collectors.toCollection(TreeSet::new));
    }
}
