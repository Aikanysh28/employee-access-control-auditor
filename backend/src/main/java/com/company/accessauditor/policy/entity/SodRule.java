package com.company.accessauditor.policy.entity;

import com.company.accessauditor.common.domain.BaseEntity;
import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.common.domain.Severity;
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
 * Separation of Duties rule: an employee must not hold all of the conflicting permissions at once.
 */
@Entity
@Table(name = "sod_rules")
public class SodRule extends BaseEntity {

    @Column(nullable = false)
    private String name;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Severity severity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EntityStatus status;

    @ManyToMany
    @JoinTable(
            name = "sod_rule_permissions",
            joinColumns = @JoinColumn(name = "sod_rule_id"),
            inverseJoinColumns = @JoinColumn(name = "permission_id"))
    private Set<Permission> conflictingPermissions = new HashSet<>();

    protected SodRule() {
    }

    public SodRule(String name, String description, Severity severity, Set<Permission> conflictingPermissions) {
        this.status = EntityStatus.ACTIVE;
        update(name, description, severity, conflictingPermissions);
    }

    public void update(String newName, String newDescription, Severity newSeverity,
                       Set<Permission> newConflictingPermissions) {
        this.name = newName;
        this.description = newDescription;
        this.severity = newSeverity;
        conflictingPermissions.clear();
        conflictingPermissions.addAll(newConflictingPermissions);
    }

    public void changeStatus(EntityStatus newStatus) {
        this.status = newStatus;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Severity getSeverity() {
        return severity;
    }

    public EntityStatus getStatus() {
        return status;
    }

    public Set<Permission> getConflictingPermissions() {
        return Collections.unmodifiableSet(conflictingPermissions);
    }
}
