package org.performancemanagement.application.service;

import org.performancemanagement.application.port.FeedbackRequestRepository;
import org.performancemanagement.application.port.NotificationRepository;
import org.performancemanagement.domain.FeedbackRequest;
import org.performancemanagement.domain.Notification;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Year;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional(isolation = Isolation.SERIALIZABLE)
public class FeedbackService {
    private final EmployeeService people;
    private final FeedbackRequestRepository feedback;
    private final NotificationRepository notifications;
    private final Clock clock;

    public FeedbackService(
            EmployeeService people,
            FeedbackRequestRepository feedback,
            NotificationRepository notifications,
            Clock clock
    ) {
        this.people = people;
        this.feedback = feedback;
        this.notifications = notifications;
        this.clock = clock;
    }

    public void ask(Set<UUID> colleagues, String context) {
        var from = people.current();
        if (colleagues == null || colleagues.isEmpty()) {
            throw new IllegalArgumentException("Choose a colleague.");
        }
        var now = clock.instant();
        int year = Year.now(clock).getValue();
        for (UUID id : colleagues) {
            if (id == null) {
                throw new IllegalArgumentException("Invalid recipient.");
            }
            feedback.save(FeedbackRequest.ask(from, people.find(id), year, context, now));
            notifications.save(new Notification(id, "You have a new feedback request.", now));
        }
    }

    public void respond(UUID id, String strengths, String suggestions, String other) {
        var employee = people.current();
        var request = feedback.findById(id).orElseThrow(NoSuchElementException::new);
        EmployeeService.require(employee.id().equals(request.provider()));
        var now = clock.instant();
        var answer = new FeedbackRequest.Answer(strengths, suggestions, other, now);
        feedback.save(request.respond(employee, Year.now(clock).getValue(), answer));
        notifications.save(new Notification(request.requester(), "You received feedback.", now));
        UUID coach = people.find(request.requester()).coachId();
        if (coach != null && !coach.equals(employee.id())) {
            notifications.save(new Notification(coach, "A coachee received feedback.", now));
        }
    }
}
