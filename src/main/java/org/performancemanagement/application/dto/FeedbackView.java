package org.performancemanagement.application.dto;

import org.performancemanagement.domain.FeedbackRequest;

import java.util.UUID;

public record FeedbackView(
        UUID id,
        String name,
        boolean received,
        String context,
        FeedbackRequest.Status status,
        FeedbackRequest.Answer answer
) {}
