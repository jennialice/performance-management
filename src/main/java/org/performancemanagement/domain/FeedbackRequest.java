package org.performancemanagement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "feedback_request")
public class FeedbackRequest {
    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID requester;

    private UUID provider;

    @Column(name = "author_name", nullable = false, length = 150)
    private String providerName;

    @Column(name = "request_year", nullable = false)
    private int year;

    @Column(name = "context_text", nullable = false, columnDefinition = "text")
    private String context;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    @Embedded
    private Answer answer;

    public enum Status { PENDING, COMPLETED, EXPIRED }

    @Embeddable
    public record Answer(
            @Column(length = 3000) String strengths,
            @Column(length = 3000) String suggestions,
            @Column(name = "other_notes", length = 3000) String other,
            @Column(name = "submitted_at") Instant submittedAt
    ) {
        public Answer {
            strengths = TextValidation.required(strengths, 3000);
            suggestions = TextValidation.required(suggestions, 3000);
            other = TextValidation.text(other, 3000);
        }
    }

    protected FeedbackRequest() {
    }

    private FeedbackRequest(
            UUID id,
            UUID requester,
            UUID provider,
            String providerName,
            int year,
            String context,
            Instant requestedAt,
            Answer answer
    ) {
        this.id = id;
        this.requester = requester;
        this.provider = provider;
        this.providerName = providerName;
        this.year = year;
        this.context = context;
        this.requestedAt = requestedAt;
        this.answer = answer;
    }

    public UUID id() {
        return id;
    }

    public UUID requester() {
        return requester;
    }

    public UUID provider() {
        return provider;
    }

    public String providerName() {
        return providerName;
    }

    public int year() {
        return year;
    }

    public String context() {
        return context;
    }

    public Instant requestedAt() {
        return requestedAt;
    }

    public Answer answer() {
        return answer;
    }

    public void detachProvider() {
        if (answer == null) {
            throw new IllegalStateException("Remove unanswered requests when the provider leaves.");
        }
        provider = null;
    }

    public static FeedbackRequest ask(Employee from, Employee to, int year, String context, Instant now) {
        if (from.id().equals(to.id())) {
            throw new IllegalArgumentException("Choose a colleague other than yourself.");
        }
        return new FeedbackRequest(UUID.randomUUID(), from.id(), to.id(), to.name(),
                year, TextValidation.text(context, 1000), now, null);
    }

    public Status status(int currentYear) {
        if (answer != null) {
            return Status.COMPLETED;
        }
        return year == currentYear ? Status.PENDING : Status.EXPIRED;
    }

    public FeedbackRequest respond(Employee author, int currentYear, Answer response) {
        if (!author.id().equals(provider) || status(currentYear) != Status.PENDING) {
            throw new IllegalStateException("This request is not open for your response.");
        }
        return new FeedbackRequest(id, requester, provider, author.name(), year,
                context, requestedAt, java.util.Objects.requireNonNull(response));
    }
}
