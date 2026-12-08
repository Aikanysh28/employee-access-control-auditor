package com.company.accessauditor.department.entity;

import com.company.accessauditor.common.domain.BaseEntity;
import com.company.accessauditor.common.domain.EntityStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "departments")
public class Department extends BaseEntity {

    @Column(nullable = false)
    private String name;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EntityStatus status;

    protected Department() {
    }

    public Department(String name, String description) {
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
}
