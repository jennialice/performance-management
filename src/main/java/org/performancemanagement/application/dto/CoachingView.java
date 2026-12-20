package org.performancemanagement.application.dto;

import java.util.List;

public record CoachingView(
        EmployeeView coachee,
        int year,
        SentPlanView sent,
        List<DiscussionView> discussions,
        List<FeedbackView> feedback
) {}
