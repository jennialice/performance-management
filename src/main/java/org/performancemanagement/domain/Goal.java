package org.performancemanagement.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "goal")
public class Goal {
    public enum Type { PERFORMANCE, DEVELOPMENT }
    public enum Level { ACHIEVED, PARTIALLY_ACHIEVED, NOT_ACHIEVED }

    // Draft and sent copies have distinct rows but share a goal ID for comments.
    @Id
    @GeneratedValue
    @Column(name = "row_id")
    private UUID rowId;

    @Column(name = "goal_id", nullable = false)
    private UUID id;

    @Column(nullable = false)
    private boolean submitted;

    @Enumerated(EnumType.STRING)
    @Column(name = "goal_type", nullable = false, length = 30)
    private Type type;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 3000)
    private String description;

    @Embedded
    private Assessment assessment;

    @ElementCollection
    @CollectionTable(name = "goal_action", joinColumns = @JoinColumn(name = "goal_row_id"))
    @OrderColumn(name = "position_index")
    private List<GoalAction> actions = new ArrayList<>();

    protected Goal() {
    }

    public Goal(UUID id, Type type, String title, String description,
                Assessment assessment, List<GoalAction> actions) {
        if (type == null || actions == null || actions.stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException("A goal needs a type and an action list.");
        }
        this.id = id;
        this.type = type;
        this.title = TextValidation.required(title, 180);
        this.description = TextValidation.text(description, 3000);
        this.assessment = assessment;
        this.actions.addAll(actions);
    }

    Goal submittedCopy() {
        var copy = new Goal(id, type, title, description, assessment, actions);
        copy.submitted = true;
        return copy;
    }

    boolean submitted() {
        return submitted;
    }

    public UUID id() {
        return id;
    }

    public Type type() {
        return type;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }

    public Assessment assessment() {
        return assessment;
    }

    public List<GoalAction> actions() {
        return List.copyOf(actions);
    }

    public boolean hasAction(UUID actionId) {
        return actions.stream().anyMatch(a -> a.id().equals(actionId));
    }
}
