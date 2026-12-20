package org.performancemanagement.infrastructure.persistence;

import org.performancemanagement.application.port.EmployeeRepository;
import org.performancemanagement.domain.Employee;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface JpaEmployeeRepository
        extends JpaRepository<Employee, UUID>, EmployeeRepository {
}
