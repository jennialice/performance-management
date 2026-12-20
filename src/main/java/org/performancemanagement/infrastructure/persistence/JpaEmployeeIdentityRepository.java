package org.performancemanagement.infrastructure.persistence;

import org.performancemanagement.application.port.EmployeeIdentityRepository;
import org.performancemanagement.domain.EmployeeIdentity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface JpaEmployeeIdentityRepository
        extends JpaRepository<EmployeeIdentity, UUID>, EmployeeIdentityRepository {
}
