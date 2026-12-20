package org.performancemanagement.application.port;

import org.performancemanagement.domain.PerformancePlan;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PerformancePlanRepository {
    Optional<PerformancePlan> findByOwnerAndYear(UUID owner, int year);

    <S extends PerformancePlan> S save(S plan);

    List<Integer> years(UUID employee);

    void deleteByOwner(UUID owner);

    default PerformancePlan load(UUID owner, int year) {
        return findByOwnerAndYear(owner, year).orElseGet(() -> PerformancePlan.start(owner, year));
    }
}
