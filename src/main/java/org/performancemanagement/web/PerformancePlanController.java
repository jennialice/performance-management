package org.performancemanagement.web;

import org.performancemanagement.application.dto.GoalView;
import org.performancemanagement.application.service.PerformancePlanService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/plans/{year}")
public class PerformancePlanController {
    private final PerformancePlanService planning;

    public PerformancePlanController(PerformancePlanService planning) {
        this.planning = planning;
    }

    public record Draft(long revision, List<GoalView> goals) {}
    public record Send(long revision, UUID assignment) {}
    public record Comment(UUID owner, UUID assignment, UUID goalId, UUID actionId, String message) {}

    @PutMapping("/draft")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revise(@PathVariable int year, @RequestBody Draft change) {
        if (change.goals() == null || change.goals().stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException("Supply a list of goals.");
        }
        planning.save(year, change.revision(), change.goals().stream().map(GoalView::toGoal).toList());
    }

    @PostMapping("/submissions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void send(@PathVariable int year, @RequestBody Send input) {
        planning.send(year, input.revision(), input.assignment());
    }

    @PostMapping("/comments")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void comment(@PathVariable int year, @RequestBody Comment input) {
        if (input.owner() == null || input.goalId() == null || input.assignment() == null) {
            throw new IllegalArgumentException("Select a shared item.");
        }
        planning.comment(input.owner(), year, input.assignment(), input.goalId(),
                input.actionId(), input.message());
    }
}
