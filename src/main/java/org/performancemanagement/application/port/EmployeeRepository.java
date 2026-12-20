package org.performancemanagement.application.port;

import org.performancemanagement.domain.Employee;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmployeeRepository {
    Optional<Employee> findById(UUID id);

    List<Employee> findAllByOrderByNameAscIdAsc();

    <S extends Employee> S saveAndFlush(S employee);

    void deleteById(UUID id);
}
