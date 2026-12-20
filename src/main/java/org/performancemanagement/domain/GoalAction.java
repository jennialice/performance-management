package org.performancemanagement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;

import java.util.UUID;

@Embeddable
public record GoalAction(
        @Column(name = "action_id", nullable = false) UUID id,
        @Column(nullable = false, length = 500) String description,
        @Embedded Assessment assessment
) {
    public GoalAction {
        description = TextValidation.required(description, 500);
    }
}
