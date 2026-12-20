package org.performancemanagement.infrastructure.persistence;

import org.performancemanagement.application.port.FeedbackRequestRepository;
import org.performancemanagement.domain.FeedbackRequest;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface JpaFeedbackRequestRepository
        extends JpaRepository<FeedbackRequest, UUID>, FeedbackRequestRepository {
    @Override
    @Query("""
            select r from FeedbackRequest r
            where (r.requester = :employee or r.provider = :employee) and r.year = :year
            order by r.requestedAt desc
            """)
    List<FeedbackRequest> forEmployee(UUID employee, int year);
}
