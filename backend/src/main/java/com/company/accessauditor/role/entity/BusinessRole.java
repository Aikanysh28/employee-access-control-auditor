package com.company.accessauditor.role.entity;

import com.company.accessauditor.common.domain.BaseEntity;
import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.permission.entity.Permission;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * An organizational role such as ACCOUNTANT that grants a set of corporate permissions to the
 * employees it is assigned to. Unrelated to the application's system roles.
 */
@Entity
@Table(name = "business_roles")
public class BusinessRole extends BaseEntity {

    @Column(nullable = false)
    private String name;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EntityStatus status;

    @ManyToMany
    @JoinTable(
            name = "role_permissions",
            joinColumns = @JoinColumn(name = "role_id"),
            inverseJoinColumns = @JoinColumn(name = "permission_id"))
    private Set<Permission> permissions = new HashSet<>();

    protected BusinessRole() {
    }

    public BusinessRole(String name, String description) {
        this.name = name;
        this.description = description;
        this.status = EntityStatus.ACTIVE;
    }

    public void update(String newName, String newDescription) {
        this.name = newName;
        this.description = newDescription;
    }

    public void changeStatus(EntityStatus newStatus) {
        this.status = newStatus;
    }

    /**
     * @return {@code false} if the role already contained the permission
     */
    public boolean addPermission(Permission permission) {
        return permissions.add(permission);
    }

    /**
     * @return {@code false} if the role did not contain the permission
     */
    public boolean removePermission(Permission permission) {
        return permissions.remove(permission);
    }

    public boolean isActive() {
        return status == EntityStatus.ACTIVE;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public EntityStatus getStatus() {
        return status;
    }

    public Set<Permission> getPermissions() {
        return Collections.unmodifiableSet(permissions);
    }
}
