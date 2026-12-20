package org.performancemanagement.application.dto;

import org.performancemanagement.domain.PerformancePlan.Submission;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SentPlanView(
        UUID assignment,
        Instant sentAt,
        long revision,
        List<GoalView> goals
) {
    public static SentPlanView from(Submission submission) {
        if (submission == null) {
            return null;
        }
        return new SentPlanView(submission.assignment(), submission.sentAt(), submission.revision(),
                submission.goals().stream().map(GoalView::from).toList());
    }
}
