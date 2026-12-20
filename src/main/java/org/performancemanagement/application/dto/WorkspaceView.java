package org.performancemanagement.application.dto;

import java.util.List;
import java.util.UUID;

public record WorkspaceView(
        EmployeeView me,
        String jobGrade,
        boolean admin,
        EmployeeView coach,
        UUID assignment,
        int currentYear,
        int year,
        List<Integer> years,
        long revision,
        List<GoalView> draft,
        SentPlanView sent,
        List<DiscussionView> discussions,
        List<FeedbackView> feedback,
        List<EmployeeView> colleagues,
        List<EmployeeView> coachees,
        List<NotificationView> notices
) {}
