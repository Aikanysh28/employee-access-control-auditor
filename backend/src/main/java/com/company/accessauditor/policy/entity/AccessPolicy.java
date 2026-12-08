package com.company.accessauditor.policy.entity;

import com.company.accessauditor.common.domain.BaseEntity;
import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.department.entity.Department;
import com.company.accessauditor.permission.entity.Permission;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * The set of permissions approved for a job title or for a department. The policy's target
 * (type, job title or department) is fixed at creation.
 */
@Entity
@Table(name = "access_policies")
public class AccessPolicy extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "policy_type", nullable = false, updatable = false)
    private PolicyType policyType;

    @Column(name = "job_title", updatable = false)
    private String jobTitle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id", updatable = false)
    private Department department;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EntityStatus status;

    @ManyToMany
    @JoinTable(
            name = "policy_permissions",
            joinColumns = @JoinColumn(name = "policy_id"),
            inverseJoinColumns = @JoinColumn(name = "permission_id"))
    private Set<Permission> allowedPermissions = new HashSet<>();

    protected AccessPolicy() {
    }

    private AccessPolicy(String name, PolicyType policyType, String jobTitle, Department department,
                         Set<Permission> allowedPermissions) {
        this.name = name;
        this.policyType = policyType;
        this.jobTitle = jobTitle;
        this.department = department;
        this.status = EntityStatus.ACTIVE;
        this.allowedPermissions = new HashSet<>(allowedPermissions);
    }

    public static AccessPolicy forJobTitle(String name, String jobTitle, Set<Permission> allowedPermissions) {
        return new AccessPolicy(name, PolicyType.JOB_TITLE, jobTitle, null, allowedPermissions);
    }

    public static AccessPolicy forDepartment(String name, Department department, Set<Permission> allowedPermissions) {
        return new AccessPolicy(name, PolicyType.DEPARTMENT, null, department, allowedPermissions);
    }

    public void update(String newName, Set<Permission> newAllowedPermissions) {
        this.name = newName;
        allowedPermissions.clear();
        allowedPermissions.addAll(newAllowedPermissions);
    }

    public void changeStatus(EntityStatus newStatus) {
        this.status = newStatus;
    }

    public String getName() {
        return name;
    }

    public PolicyType getPolicyType() {
        return policyType;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public Department getDepartment() {
        return department;
    }

    public EntityStatus getStatus() {
        return status;
    }

    public Set<Permission> getAllowedPermissions() {
        return Collections.unmodifiableSet(allowedPermissions);
    }
}
