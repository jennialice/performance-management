package org.performancemanagement.application.service;

import org.performancemanagement.application.dto.DirectoryEntry;
import org.performancemanagement.application.port.ConversationRepository;
import org.performancemanagement.application.port.CurrentUser;
import org.performancemanagement.application.port.EmployeeIdentityRepository;
import org.performancemanagement.application.port.EmployeeRepository;
import org.performancemanagement.application.port.FeedbackRequestRepository;
import org.performancemanagement.application.port.NotificationRepository;
import org.performancemanagement.application.port.PerformancePlanRepository;
import org.performancemanagement.domain.Employee;
import org.performancemanagement.domain.EmployeeIdentity;
import org.performancemanagement.domain.Notification;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional(isolation = Isolation.SERIALIZABLE)
public class EmployeeService {
    public static class Forbidden extends RuntimeException {}

    private final EmployeeRepository employees;
    private final EmployeeIdentityRepository identities;
    private final CurrentUser currentUser;
    private final NotificationRepository notifications;
    private final FeedbackRequestRepository feedback;
    private final PerformancePlanRepository plans;
    private final ConversationRepository conversations;
    private final Clock clock;

    public EmployeeService(
            EmployeeRepository employees,
            EmployeeIdentityRepository identities,
            CurrentUser currentUser,
            NotificationRepository notifications,
            FeedbackRequestRepository feedback,
            PerformancePlanRepository plans,
            ConversationRepository conversations,
            Clock clock
    ) {
        this.employees = employees;
        this.identities = identities;
        this.currentUser = currentUser;
        this.notifications = notifications;
        this.feedback = feedback;
        this.plans = plans;
        this.conversations = conversations;
        this.clock = clock;
    }

    public Employee onLogin(CurrentUser.Identity identity, String name, String email) {
        var existing = lookup(identity);
        if (existing.isPresent()) {
            Employee employee = existing.get();
            employee.updateProfile(name, email);
            return employee;
        }

        Employee employee = employees.saveAndFlush(new Employee(UUID.randomUUID(), name, email));
        identities.save(new EmployeeIdentity(employee.id(), identity.issuer(), identity.subject()));
        return employee;
    }

    private Optional<Employee> lookup(CurrentUser.Identity identity) {
        return identities.findByIssuerAndSubject(identity.issuer(), identity.subject())
                .flatMap(link -> employees.findById(link.employeeId()));
    }

    static void require(boolean allowed) {
        if (!allowed) {
            throw new Forbidden();
        }
    }

    public Employee current() {
        return lookup(currentUser.identity()).orElseThrow(Forbidden::new);
    }

    public Employee find(UUID id) {
        return employees.findById(id).orElseThrow(NoSuchElementException::new);
    }

    public void grade(String grade) {
        current().changeGrade(grade);
    }

    public List<DirectoryEntry> directory() {
        current();
        require(currentUser.admin());
        return employees.findAllByOrderByNameAscIdAsc().stream()
                .map(e -> new DirectoryEntry(e.id(), e.name(), e.email(), e.coachId()))
                .toList();
    }

    public void assign(UUID employeeId, UUID coachId) {
        current();
        require(currentUser.admin());
        Employee employee = find(employeeId);
        if (Objects.equals(employee.coachId(), coachId)) {
            return;
        }

        if (coachId == null) {
            employee.removeCoach();
        } else {
            employee.assignCoach(find(coachId));
            notifyEmployee(coachId, "You have a new coachee.");
        }
        notifyEmployee(employeeId, "Your coach assignment changed.");
    }

    public void remove(UUID employeeId) {
        Employee admin = current();
        require(currentUser.admin() && !admin.id().equals(employeeId));
        find(employeeId);
        for (var employee : employees.findAllByOrderByNameAscIdAsc()) {
            if (employee.coachedBy(employeeId)) {
                employee.removeCoach();
                notifyEmployee(employee.id(), "You no longer have an assigned coach.");
            }
        }
        removeFeedbackLinks(employeeId);
        conversations.deleteByOwner(employeeId);
        plans.deleteByOwner(employeeId);
        notifications.deleteByRecipient(employeeId);
        identities.deleteById(employeeId);
        employees.deleteById(employeeId);
    }

    private void removeFeedbackLinks(UUID employeeId) {
        feedback.deleteByRequester(employeeId);
        for (var request : feedback.findByProvider(employeeId)) {
            if (request.answer() == null) {
                feedback.deleteById(request.id());
            } else {
                request.detachProvider();
            }
        }
    }

    private void notifyEmployee(UUID recipient, String message) {
        notifications.save(new Notification(recipient, message, clock.instant()));
    }
}
