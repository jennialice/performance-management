package org.performancemanagement.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "conversation")
public class Conversation {
    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private UUID owner;

    @Column(name = "plan_year", nullable = false)
    private int year;

    @Column(name = "assignment_id", nullable = false)
    private UUID assignment;

    @Column(name = "goal_id", nullable = false)
    private UUID goalId;

    @Column(name = "action_id")
    private UUID actionId;

    @Column(nullable = false, length = 500)
    private String topic;

    @ElementCollection
    @CollectionTable(name = "plan_comment", joinColumns = @JoinColumn(name = "conversation_id"))
    @OrderColumn(name = "position_index")
    private List<Comment> comments = new ArrayList<>();

    protected Conversation() {
    }

    private Conversation(
            UUID id,
            UUID owner,
            int year,
            UUID assignment,
            UUID goalId,
            UUID actionId,
            String topic
    ) {
        this.id = id;
        this.owner = owner;
        this.year = year;
        this.assignment = assignment;
        this.goalId = goalId;
        this.actionId = actionId;
        this.topic = topic;
    }

    public UUID id() {
        return id;
    }

    public UUID owner() {
        return owner;
    }

    public int year() {
        return year;
    }

    public UUID assignment() {
        return assignment;
    }

    public UUID goalId() {
        return goalId;
    }

    public UUID actionId() {
        return actionId;
    }

    public String topic() {
        return topic;
    }

    public List<Comment> comments() {
        return List.copyOf(comments);
    }

    public static Conversation start(PerformancePlan.Submission snapshot, UUID owner, int year,
                                     UUID goalId, UUID actionId) {
        if (!snapshot.contains(goalId, actionId)) {
            throw new IllegalArgumentException("Choose a submitted goal or action.");
        }
        Goal goal = snapshot.goals().stream().filter(g -> g.id().equals(goalId)).findFirst().orElseThrow();
        String topic = actionId == null ? goal.title() : goal.actions().stream()
                .filter(a -> a.id().equals(actionId)).findFirst().orElseThrow().description();
        return new Conversation(UUID.randomUUID(), owner, year, snapshot.assignment(),
                goalId, actionId, topic);
    }

    public boolean active(Employee employee) {
        return employee.id().equals(owner) && assignment.equals(employee.assignmentId());
    }

    public Conversation post(Employee author, Employee employee, PerformancePlan plan,
                             String message, Instant now) {
        var visible = plan.sharedWith(employee.assignmentId());
        if (!active(employee) || !owner.equals(plan.owner()) || year != plan.year()
                || visible == null || !visible.contains(goalId, actionId)) {
            throw new IllegalStateException("This conversation is closed.");
        }
        boolean reply = author.id().equals(owner) && !comments.isEmpty();
        if (!employee.coachedBy(author.id()) && !reply) {
            throw new IllegalArgumentException("Only the assigned coach can start a conversation.");
        }
        comments.add(new Comment(author.name(), TextValidation.required(message, 3000), now));
        return this;
    }
}
