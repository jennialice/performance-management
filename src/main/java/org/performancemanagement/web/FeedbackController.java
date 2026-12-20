package org.performancemanagement.web;

import org.performancemanagement.application.service.FeedbackService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {
    private final FeedbackService feedback;

    public FeedbackController(FeedbackService feedback) {
        this.feedback = feedback;
    }

    public record Request(Set<UUID> recipients, String context) {}
    public record Response(String strengths, String suggestions, String other) {}

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void ask(@RequestBody Request request) {
        feedback.ask(request.recipients(), request.context());
    }

    @PostMapping("/{id}/responses")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void respond(@PathVariable UUID id, @RequestBody Response answer) {
        feedback.respond(id, answer.strengths(), answer.suggestions(), answer.other());
    }
}
