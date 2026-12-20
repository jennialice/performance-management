package org.performancemanagement.web;

import org.performancemanagement.application.dto.DirectoryEntry;
import org.performancemanagement.application.service.EmployeeService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class EmployeeController {
    private final EmployeeService employees;

    public EmployeeController(EmployeeService employees) {
        this.employees = employees;
    }

    public record Grade(String jobGrade) {}
    public record Assignment(UUID coachId) {}

    @PutMapping("/me/grade")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setGrade(@RequestBody Grade grade) {
        employees.grade(grade.jobGrade());
    }

    @GetMapping("/admin/employees")
    public List<DirectoryEntry> directory() {
        return employees.directory();
    }

    @PutMapping("/admin/employees/{id}/coach")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assign(@PathVariable UUID id, @RequestBody Assignment input) {
        employees.assign(id, input.coachId());
    }

    @DeleteMapping("/admin/employees/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable UUID id) {
        employees.remove(id);
    }
}
