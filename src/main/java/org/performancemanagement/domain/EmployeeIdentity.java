package org.performancemanagement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "employee_identity", uniqueConstraints = @UniqueConstraint(columnNames = {"issuer", "subject"}))
public class EmployeeIdentity {
    @Id
    @Column(name = "employee_id")
    private UUID employeeId;

    @Column(nullable = false, length = 512)
    private String issuer;

    @Column(nullable = false)
    private String subject;

    protected EmployeeIdentity() {
    }

    public EmployeeIdentity(UUID employeeId, String issuer, String subject) {
        this.employeeId = Objects.requireNonNull(employeeId);
        this.issuer = Objects.requireNonNull(issuer);
        this.subject = Objects.requireNonNull(subject);
    }

    public UUID employeeId() {
        return employeeId;
    }
}
