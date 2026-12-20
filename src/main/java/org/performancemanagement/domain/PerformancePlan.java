package org.performancemanagement.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "annual_plan", uniqueConstraints = @UniqueConstraint(columnNames = {"owner_id", "plan_year"}))
public class PerformancePlan {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private UUID owner;

    @Column(name = "plan_year", nullable = false)
    private int year;

    @Column(nullable = false)
    private long revision;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "plan_id", nullable = false)
    @OrderColumn(name = "position_index")
    private List<Goal> goals = new ArrayList<>();

    @Column(name = "sent_assignment")
    private UUID sentAssignment;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "sent_revision")
    private Long sentRevision;

    public record Submission(UUID assignment, Instant sentAt, long revision, List<Goal> goals) {
        public Submission {
            goals = List.copyOf(goals);
        }

        public boolean contains(UUID goalId, UUID actionId) {
            return goals.stream().anyMatch(goal -> goal.id().equals(goalId)
                    && (actionId == null || goal.hasAction(actionId)));
        }
    }

    protected PerformancePlan() {
    }

    public static PerformancePlan start(UUID owner, int year) {
        var plan = new PerformancePlan();
        plan.owner = owner;
        plan.year = year;
        return plan;
    }

    public UUID owner() {
        return owner;
    }

    public int year() {
        return year;
    }

    public long revision() {
        return revision;
    }

    public List<Goal> draft() {
        return goals.stream().filter(goal -> !goal.submitted()).toList();
    }

    public Submission sent() {
        if (sentAssignment == null) {
            return null;
        }
        var published = goals.stream().filter(Goal::submitted).toList();
        return new Submission(sentAssignment, sentAt, sentRevision, published);
    }

    public void checkYear(int currentYear) {
        if (currentYear != year) {
            throw new IllegalStateException("Only the current calendar year can be edited.");
        }
    }

    private void checkRevision(int currentYear, long expected) {
        checkYear(currentYear);
        if (revision != expected) {
            throw new IllegalStateException("This plan changed in another window. Reload before continuing.");
        }
    }

    public PerformancePlan revise(int currentYear, long expected, List<Goal> changes) {
        checkRevision(currentYear, expected);
        if (changes == null || changes.stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException("Supply a list of goals.");
        }
        Set<UUID> used = new HashSet<>();
        List<Goal> updated = changes.stream().map(goal -> reconcile(goal, used)).toList();
        goals.removeIf(goal -> !goal.submitted());
        goals.addAll(updated);
        revision++;
        return this;
    }

    // Only the server assigns new IDs. Replies must never follow an ID to a different goal.
    private Goal reconcile(Goal input, Set<UUID> used) {
        Goal old = input.id() == null ? null : draft().stream()
                .filter(g -> g.id().equals(input.id())).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown goal."));
        UUID id = resolve(input.id(), used);
        List<GoalAction> actions = input.actions().stream().map(action -> {
            if (action.id() != null && (old == null || !old.hasAction(action.id()))) {
                throw new IllegalArgumentException("This action does not belong to the goal.");
            }
            return new GoalAction(resolve(action.id(), used), action.description(), action.assessment());
        }).toList();
        return new Goal(id, input.type(), input.title(), input.description(), input.assessment(), actions);
    }

    private UUID resolve(UUID supplied, Set<UUID> used) {
        UUID id = supplied == null ? UUID.randomUUID() : supplied;
        if (!used.add(id)) {
            throw new IllegalArgumentException("A goal or action was included twice.");
        }
        return id;
    }

    public Submission sharedWith(UUID currentAssignment) {
        if (currentAssignment == null || !currentAssignment.equals(sentAssignment)) {
            return null;
        }
        return sent();
    }

    public PerformancePlan send(int currentYear, long expected, UUID assignment, Instant now) {
        checkRevision(currentYear, expected);
        if (assignment == null) {
            throw new IllegalStateException("You need a coach before you can send your plan.");
        }
        // Sending an empty replacement withdraws every previously submitted goal.
        if (draft().isEmpty() && sharedWith(assignment) == null) {
            throw new IllegalStateException("Create a goal first.");
        }
        var replacement = draft().stream().map(Goal::submittedCopy).toList();
        goals.removeIf(Goal::submitted);
        goals.addAll(replacement);
        sentAssignment = assignment;
        sentRevision = revision;
        sentAt = now;
        return this;
    }
}
