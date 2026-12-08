package com.company.accessauditor.user.entity;

import com.company.accessauditor.common.domain.BaseEntity;
import com.company.accessauditor.common.domain.EntityStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * An account that can log into the auditor application. Not to be confused with an employee.
 */
@Entity
@Table(name = "users")
public class User extends BaseEntity {

    @Column(nullable = false)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EntityStatus status;

    @ManyToMany
    @JoinTable(
            name = "user_system_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "system_role_id"))
    private Set<SystemRole> systemRoles = new HashSet<>();

    protected User() {
    }

    public User(String email, String passwordHash, Set<SystemRole> systemRoles) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.status = EntityStatus.ACTIVE;
        this.systemRoles = new HashSet<>(systemRoles);
    }

    public boolean isActive() {
        return status == EntityStatus.ACTIVE;
    }

    public Set<SystemRoleName> getSystemRoleNames() {
        return systemRoles.stream().map(SystemRole::getName).collect(Collectors.toUnmodifiableSet());
    }

    public void changeStatus(EntityStatus newStatus) {
        this.status = newStatus;
    }

    public void changePasswordHash(String newPasswordHash) {
        this.passwordHash = newPasswordHash;
    }

    public void replaceSystemRoles(Set<SystemRole> newSystemRoles) {
        systemRoles.clear();
        systemRoles.addAll(newSystemRoles);
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public EntityStatus getStatus() {
        return status;
    }
}
