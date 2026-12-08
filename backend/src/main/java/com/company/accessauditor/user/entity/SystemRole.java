package com.company.accessauditor.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/**
 * Reference data seeded by Flyway; never changed by the application.
 */
@Entity
@Immutable
@Table(name = "system_roles")
public class SystemRole {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true)
    private SystemRoleName name;

    protected SystemRole() {
    }

    public UUID getId() {
        return id;
    }

    public SystemRoleName getName() {
        return name;
    }
}
