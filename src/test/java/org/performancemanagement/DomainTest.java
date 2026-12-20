package org.performancemanagement;

import org.performancemanagement.domain.Assessment;
import org.performancemanagement.domain.GoalAction;
import org.performancemanagement.domain.Conversation;
import org.performancemanagement.domain.Employee;
import org.performancemanagement.domain.FeedbackRequest;
import org.performancemanagement.domain.Goal;
import org.performancemanagement.domain.PerformancePlan;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DomainTest {
    private static final Instant NOW = Instant.parse("2026-02-01T10:00:00Z");
    private final Employee bob = employee("Bob");
    private final Employee alice = employee("Alice");

    @BeforeEach
    void assignCoach() {
        alice.assignCoach(bob);
    }

    private Employee employee(String name) {
        return new Employee(UUID.randomUUID(), name, name + "@example.test");
    }

    private PerformancePlan example() {
        var action = new GoalAction(null, "Attend a workshop", null);
        var goal = new Goal(null, Goal.Type.DEVELOPMENT, "Learn Java", "", null, List.of(action));
        return PerformancePlan.start(alice.id(), 2026).revise(2026, 0, List.of(goal));
    }

    @Test
    void editingAnActionLeavesTheSubmittedVersionUntouched() {
        var plan = example().send(2026, 1, alice.assignmentId(), NOW);
        var goal = plan.draft().getFirst();
        var action = goal.actions().getFirst();
        var review = new Assessment(Goal.Level.ACHIEVED, "Delivered");
        var revised = new GoalAction(action.id(), "Changed action", review);
        var goalEdit = new Goal(goal.id(), goal.type(), goal.title(), "", review, List.of(revised));
        var draft = plan.revise(2026, 1, List.of(goalEdit));

        var shared = draft.sent().goals().getFirst();
        assertNotSame(goal, shared);
        assertEquals(goal.id(), shared.id());
        assertEquals(goal.actions(), shared.actions());
        assertNull(draft.sent().goals().getFirst().assessment());
        assertEquals(revised, draft.send(2026, 2, alice.assignmentId(), NOW)
                .sent().goals().getFirst().actions().getFirst());
    }

    @Test
    void anEmptySubmissionRemovesPreviouslySharedGoals() {
        var plan = example().send(2026, 1, alice.assignmentId(), NOW);
        var removed = plan.revise(2026, 1, List.of());
        assertEquals(1, removed.sent().goals().size());
        assertTrue(removed.send(2026, 2, alice.assignmentId(), NOW).sent().goals().isEmpty());
    }

    @Test
    void yearAndRevisionProtectAgainstLateOrStaleSaves() {
        var plan = example();
        assertThrows(IllegalStateException.class, () -> plan.revise(2027, 1, List.of()));
        assertThrows(IllegalStateException.class, () -> plan.send(2027, 1, alice.assignmentId(), NOW));
        assertThrows(IllegalStateException.class, () -> plan.revise(2026, 0, List.of()));
        assertThrows(IllegalStateException.class, () -> plan.send(2026, 1, null, NOW));
    }

    @Test
    void employeeCannotAttachAnUnrelatedAction() {
        var plan = example();
        var goal = new Goal(null, Goal.Type.PERFORMANCE, "Second", "", null,
                plan.draft().getFirst().actions());
        assertThrows(IllegalArgumentException.class, () -> plan.revise(2026, 1, List.of(goal)));
    }

    @Test
    void reassignmentCannotReactivateAnOldConversation() {
        var plan = example().send(2026, 1, alice.assignmentId(), NOW);
        var goal = plan.draft().getFirst();
        var thread = Conversation.start(plan.sent(), alice.id(), 2026, goal.id(), null)
                .post(bob, alice, plan, "How did it go?", NOW)
                .post(alice, alice, plan, "Well!", NOW);
        assertEquals(2, thread.comments().size());
        alice.removeCoach();
        alice.assignCoach(bob);
        assertFalse(thread.active(alice));
        assertNull(plan.sharedWith(alice.assignmentId()));
        assertThrows(IllegalStateException.class, () -> thread.post(bob, alice, plan, "Again", NOW));
    }

    @Test
    void assigningTheSameCoachTwiceKeepsTheOriginalAssignment() {
        var assignment = alice.assignmentId();
        alice.assignCoach(bob);
        assertEquals(assignment, alice.assignmentId());
        assertEquals("Bob", alice.getCoach().name());
    }

    @Test
    void coachingCyclesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> bob.assignCoach(alice));
        assertThrows(IllegalArgumentException.class, () -> bob.assignCoach(bob));
    }

    @Test
    void onlyTheRecipientCanRespondOnceAndInTheSameYear() {
        var question = FeedbackRequest.ask(alice, bob, 2026, "Project A", NOW);
        var answer = new FeedbackRequest.Answer("Focused", "Give more detail", "", NOW);
        assertEquals(FeedbackRequest.Status.EXPIRED, question.status(2027));
        assertThrows(IllegalStateException.class, () -> question.respond(bob, 2027, answer));
        assertThrows(IllegalStateException.class, () -> question.respond(alice, 2026, answer));
        var completed = question.respond(bob, 2026, answer);
        assertThrows(IllegalStateException.class, () -> completed.respond(bob, 2026, answer));
        assertEquals(FeedbackRequest.Status.COMPLETED, completed.status(2027));
        assertThrows(IllegalArgumentException.class, () -> FeedbackRequest.ask(alice, alice, 2026, "", NOW));
    }
}
