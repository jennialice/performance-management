package org.performancemanagement.web;

import org.performancemanagement.application.dto.CoachingView;
import org.performancemanagement.application.dto.WorkspaceView;
import org.performancemanagement.application.service.WorkspaceService;

import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class WorkspaceController {
    private final WorkspaceService workspace;

    public WorkspaceController(WorkspaceService workspace) {
        this.workspace = workspace;
    }

    @GetMapping("/csrf")
    public Map<String, String> token(CsrfToken token) {
        return Map.of("header", token.getHeaderName(), "value", token.getToken(),
                "parameter", token.getParameterName());
    }

    @GetMapping("/workspace")
    public WorkspaceView personal(@RequestParam(required = false) Integer year) {
        return workspace.personal(year);
    }

    @GetMapping("/coachees/{id}")
    public CoachingView coachee(@PathVariable UUID id, @RequestParam int year) {
        return workspace.coaching(id, year);
    }

    @DeleteMapping("/notifications/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void dismiss(@PathVariable UUID id) {
        workspace.dismiss(id);
    }
}
