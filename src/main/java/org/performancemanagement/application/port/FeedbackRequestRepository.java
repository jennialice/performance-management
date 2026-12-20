package org.performancemanagement.application.port;

import org.performancemanagement.domain.FeedbackRequest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FeedbackRequestRepository {
    Optional<FeedbackRequest> findById(UUID id);

    <S extends FeedbackRequest> S save(S request);

    List<FeedbackRequest> forEmployee(UUID employee, int year);

    List<FeedbackRequest> findByProvider(UUID provider);

    void deleteById(UUID id);

    void deleteByRequester(UUID requester);
}
