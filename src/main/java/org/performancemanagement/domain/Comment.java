package org.performancemanagement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.Instant;

@Embeddable
public record Comment(
        @Column(nullable = false, length = 150) String author,
        @Column(nullable = false, length = 3000) String message,
        @Column(name = "written_at", nullable = false) Instant time
) {}
