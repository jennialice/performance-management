package org.performancemanagement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notice")
public class Notification {
    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID recipient;

    @Column(nullable = false, length = 200)
    private String message;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;

    protected Notification() {
    }

    public Notification(UUID recipient, String message, Instant when) {
        this.id = UUID.randomUUID();
        this.recipient = recipient;
        this.message = message;
        this.sentAt = when;
    }

    public UUID id() {
        return id;
    }

    public String message() {
        return message;
    }

    public Instant sentAt() {
        return sentAt;
    }
}
