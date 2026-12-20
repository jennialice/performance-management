package org.performancemanagement.application.port;

import org.performancemanagement.domain.EmployeeIdentity;

import java.util.Optional;
import java.util.UUID;

public interface EmployeeIdentityRepository {
    Optional<EmployeeIdentity> findByIssuerAndSubject(String issuer, String subject);

    <S extends EmployeeIdentity> S save(S identity);

    void deleteById(UUID employeeId);
}
