package com.company.accessauditor.access.entity;

import com.company.accessauditor.employee.entity.Employee;
import com.company.accessauditor.role.entity.BusinessRole;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "employee_roles")
public class RoleAssignment extends AccessAssignment {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false, updatable = false)
    private BusinessRole role;

    protected RoleAssignment() {
    }

    public RoleAssignment(Employee employee, BusinessRole role, Instant assignedAt, Instant expiresAt,
                          UUID assignedBy, String reason) {
        super(employee, assignedAt, expiresAt, assignedBy, reason);
        this.role = role;
    }

    public BusinessRole getRole() {
        return role;
    }
}
