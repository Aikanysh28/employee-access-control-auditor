package com.company.accessauditor.permission.entity;

import com.company.accessauditor.common.domain.BaseEntity;
import com.company.accessauditor.common.domain.EntityStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * An atomic corporate permission, for example {@code FINANCE_READ}. Granting one permission never
 * implies another.
 */
@Entity
@Table(name = "permissions")
public class Permission extends BaseEntity {

    @Column(nullable = false, updatable = false)
    private String name;

    private String description;

    @Column(nullable = false)
    private String resource;

    @Column(nullable = false)
    private String action;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EntityStatus status;

    protected Permission() {
    }

    public Permission(String name, String description, String resource, String action) {
        this.name = name;
        this.description = description;
        this.resource = resource;
        this.action = action;
        this.status = EntityStatus.ACTIVE;
    }

    /**
     * The name is the stable identifier used in policies, SoD rules and violation fingerprints,
     * so only the descriptive fields can change.
     */
    public void update(String newDescription, String newResource, String newAction) {
        this.description = newDescription;
        this.resource = newResource;
        this.action = newAction;
    }

    public void changeStatus(EntityStatus newStatus) {
        this.status = newStatus;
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

    public String getResource() {
        return resource;
    }

    public String getAction() {
        return action;
    }

    public EntityStatus getStatus() {
        return status;
    }
}
