package com.company.accessauditor.employee.entity;

import com.company.accessauditor.common.domain.BaseEntity;
import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.department.entity.Department;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * An employee of the organization whose corporate access rights are audited.
 * <p>
 * The linked application user is referenced by id only: users and employees are separate
 * aggregates, and application logins never change {@link #lastLoginAt}.
 */
@Entity
@Table(name = "employees")
public class Employee extends BaseEntity {

    @Column(name = "employee_number", nullable = false)
    private String employeeNumber;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Column(nullable = false)
    private String email;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(name = "job_title", nullable = false)
    private String jobTitle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EntityStatus status;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "hired_at", nullable = false)
    private LocalDate hiredAt;

    @Column(name = "user_id")
    private UUID userId;

    protected Employee() {
    }

    public Employee(EmployeeDetails details, Department department) {
        this.status = EntityStatus.ACTIVE;
        update(details, department);
    }

    public void update(EmployeeDetails details, Department newDepartment) {
        this.employeeNumber = details.employeeNumber();
        this.firstName = details.firstName();
        this.lastName = details.lastName();
        this.email = details.email();
        this.jobTitle = details.jobTitle();
        this.hiredAt = details.hiredAt();
        this.department = newDepartment;
    }

    public void changeStatus(EntityStatus newStatus) {
        this.status = newStatus;
    }

    public void recordCorporateLogin(Instant loginAt) {
        this.lastLoginAt = loginAt;
    }

    public void linkUser(UUID linkedUserId) {
        this.userId = linkedUserId;
    }

    public boolean isActive() {
        return status == EntityStatus.ACTIVE;
    }

    public String getEmployeeNumber() {
        return employeeNumber;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getEmail() {
        return email;
    }

    public Department getDepartment() {
        return department;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public EntityStatus getStatus() {
        return status;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }

    public LocalDate getHiredAt() {
        return hiredAt;
    }

    public UUID getUserId() {
        return userId;
    }

    /**
     * Editable personal and organizational data of an employee.
     */
    public record EmployeeDetails(
            String employeeNumber,
            String firstName,
            String lastName,
            String email,
            String jobTitle,
            LocalDate hiredAt) {
    }
}
