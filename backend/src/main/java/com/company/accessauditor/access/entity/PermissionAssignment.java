package com.company.accessauditor.access.entity;

import com.company.accessauditor.employee.entity.Employee;
import com.company.accessauditor.permission.entity.Permission;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * A permission granted to an employee directly, outside of any business role.
 */
@Entity
@Table(name = "employee_permissions")
public class PermissionAssignment extends AccessAssignment {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "permission_id", nullable = false, updatable = false)
    private Permission permission;

    protected PermissionAssignment() {
    }

    public PermissionAssignment(Employee employee, Permission permission, Instant assignedAt, Instant expiresAt,
                                UUID assignedBy, String reason) {
        super(employee, assignedAt, expiresAt, assignedBy, reason);
        this.permission = permission;
    }

    public Permission getPermission() {
        return permission;
    }
}
