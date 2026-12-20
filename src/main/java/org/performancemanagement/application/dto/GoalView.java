package org.performancemanagement.application.dto;

import org.performancemanagement.domain.Assessment;
import org.performancemanagement.domain.Goal;
import org.performancemanagement.domain.GoalAction;

import java.util.List;
import java.util.UUID;

// The editor and both read views use the same fields. Database keys stay private.
public record GoalView(
        UUID id,
        Goal.Type type,
        String title,
        String description,
        Assessment assessment,
        List<GoalAction> actions
) {
    public static GoalView from(Goal goal) {
        return new GoalView(goal.id(), goal.type(), goal.title(), goal.description(),
                goal.assessment(), goal.actions());
    }

    public Goal toGoal() {
        return new Goal(id, type, title, description, assessment, actions);
    }
}
