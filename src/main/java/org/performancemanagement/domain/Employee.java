package org.performancemanagement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "employee")
public class Employee {
    @Id
    private UUID id;

    @Column(name = "full_name", nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "grade", length = 50)
    private String jobGrade;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coach_id")
    private Employee coach;

    @Column(name = "assignment_id", unique = true)
    private UUID assignmentId;

    protected Employee() {
    }

    public Employee(UUID id, String name, String email) {
        this.id = Objects.requireNonNull(id);
        updateProfile(name, email);
    }

    public void updateProfile(String name, String email) {
        String validName = TextValidation.required(name, 150);
        String validEmail = TextValidation.required(email, 254).toLowerCase(Locale.ROOT);
        this.name = validName;
        this.email = validEmail;
    }

    public void changeGrade(String grade) {
        jobGrade = TextValidation.required(grade, 50);
    }

    public void assignCoach(Employee proposedCoach) {
        Objects.requireNonNull(proposedCoach);
        if (coachedBy(proposedCoach.id())) {
            return;
        }

        var visited = new HashSet<UUID>();
        visited.add(id);
        for (Employee next = proposedCoach; next != null; next = next.getCoach()) {
            if (!visited.add(next.id())) {
                throw new IllegalArgumentException("This would create a circular coaching relationship.");
            }
        }

        coach = proposedCoach;
        // A returning coach must receive a new submission before seeing a plan again.
        assignmentId = UUID.randomUUID();
    }

    public void removeCoach() {
        coach = null;
        assignmentId = null;
    }

    public boolean coachedBy(UUID colleague) {
        return coach != null && coach.id().equals(colleague);
    }

    public UUID id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String email() {
        return email;
    }

    public String jobGrade() {
        return jobGrade;
    }

    public Employee getCoach() {
        return coach;
    }

    public UUID coachId() {
        return coach == null ? null : coach.id();
    }

    public UUID assignmentId() {
        return assignmentId;
    }
}
