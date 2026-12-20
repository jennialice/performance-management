package org.performancemanagement.application.dto;

import org.performancemanagement.domain.Comment;

import java.util.List;
import java.util.UUID;

public record DiscussionView(
        UUID goalId,
        UUID actionId,
        String topic,
        boolean current,
        List<Comment> comments
) {}
