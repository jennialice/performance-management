package org.performancemanagement.application.service;

import org.performancemanagement.application.port.ConversationRepository;
import org.performancemanagement.application.port.NotificationRepository;
import org.performancemanagement.application.port.PerformancePlanRepository;
import org.performancemanagement.domain.Conversation;
import org.performancemanagement.domain.Goal;
import org.performancemanagement.domain.Notification;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Year;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional(isolation = Isolation.SERIALIZABLE)
public class PerformancePlanService {
    private final EmployeeService people;
    private final PerformancePlanRepository plans;
    private final ConversationRepository conversations;
    private final NotificationRepository notifications;
    private final Clock clock;

    public PerformancePlanService(
            EmployeeService people,
            PerformancePlanRepository plans,
            ConversationRepository conversations,
            NotificationRepository notifications,
            Clock clock
    ) {
        this.people = people;
        this.plans = plans;
        this.conversations = conversations;
        this.notifications = notifications;
        this.clock = clock;
    }

    public void save(int year, long revision, List<Goal> goals) {
        var employee = people.current();
        var plan = plans.load(employee.id(), year);
        plans.save(plan.revise(Year.now(clock).getValue(), revision, goals));
    }

    public void send(int year, long revision, UUID assignmentId) {
        var owner = people.current();
        if (owner.assignmentId() == null || !owner.assignmentId().equals(assignmentId)) {
            throw new IllegalStateException("Refresh and check your current coach before sending.");
        }
        var plan = plans.load(owner.id(), year);
        var updated = plan.send(Year.now(clock).getValue(), revision, owner.assignmentId(), clock.instant());
        plans.save(updated);

        var submission = updated.sent();
        // A private draft deletion must not be visible through missing comments.
        for (var thread : conversations.findByOwnerAndYear(owner.id(), year)) {
            if (!submission.contains(thread.goalId(), thread.actionId())) {
                conversations.deleteById(thread.id());
            }
        }
        notifications.save(new Notification(owner.coachId(), "A coachee sent a plan for " + year + ".", clock.instant()));
    }

    public void comment(UUID ownerId, int year, UUID assignmentId, UUID goalId, UUID actionId, String text) {
        var author = people.current();
        var owner = people.find(ownerId);
        EmployeeService.require(ownerId.equals(author.id()) || owner.coachedBy(author.id()));
        var plan = plans.load(ownerId, year);
        var snapshot = plan.sharedWith(owner.assignmentId());
        EmployeeService.require(snapshot != null && snapshot.assignment().equals(assignmentId));
        plan.checkYear(Year.now(clock).getValue());
        Conversation thread = conversations.findByOwnerAndYear(ownerId, year).stream()
                .filter(c -> c.active(owner) && c.goalId().equals(goalId) && Objects.equals(c.actionId(), actionId))
                .findFirst()
                .orElseGet(() -> Conversation.start(snapshot, ownerId, year, goalId, actionId));
        conversations.save(thread.post(author, owner, plan, text, clock.instant()));
        UUID recipient = author.id().equals(ownerId) ? owner.coachId() : ownerId;
        notifications.save(new Notification(recipient, "A new comment was added to a shared plan.", clock.instant()));
    }
}
