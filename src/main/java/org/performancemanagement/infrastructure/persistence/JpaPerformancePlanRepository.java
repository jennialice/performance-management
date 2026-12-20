package org.performancemanagement.infrastructure.persistence;

import org.performancemanagement.application.port.PerformancePlanRepository;
import org.performancemanagement.domain.PerformancePlan;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface JpaPerformancePlanRepository
        extends JpaRepository<PerformancePlan, UUID>, PerformancePlanRepository {
    @Override
    @Query("""
            select p.year from PerformancePlan p where p.owner = :employee
            union
            select r.year from FeedbackRequest r where r.requester = :employee or r.provider = :employee
            """)
    List<Integer> years(UUID employee);
}
