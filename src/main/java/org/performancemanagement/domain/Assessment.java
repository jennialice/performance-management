package org.performancemanagement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import org.performancemanagement.domain.Goal.Level;

@Embeddable
public record Assessment(
        @Enumerated(EnumType.STRING) @Column(name = "achievement", length = 30) Level level,
        @Column(length = 3000) String reflection
) {
    public Assessment {
        reflection = TextValidation.text(reflection, 3000);
    }
}
