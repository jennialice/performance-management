package org.performancemanagement.application.service;

import org.performancemanagement.application.dto.CoachingView;
import org.performancemanagement.application.dto.DiscussionView;
import org.performancemanagement.application.dto.EmployeeView;
import org.performancemanagement.application.dto.FeedbackView;
import org.performancemanagement.application.dto.GoalView;
import org.performancemanagement.application.dto.NotificationView;
import org.performancemanagement.application.dto.SentPlanView;
import org.performancemanagement.application.dto.WorkspaceView;
import org.performancemanagement.application.port.ConversationRepository;
import org.performancemanagement.application.port.CurrentUser;
import org.performancemanagement.application.port.EmployeeRepository;
import org.performancemanagement.application.port.FeedbackRequestRepository;
import org.performancemanagement.application.port.NotificationRepository;
import org.performancemanagement.application.port.PerformancePlanRepository;
import org.performancemanagement.domain.Employee;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Year;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class WorkspaceService {
    private final EmployeeService people;
    private final EmployeeRepository employees;
    private final CurrentUser currentUser;
    private final PerformancePlanRepository plans;
    private final ConversationRepository conversations;
    private final FeedbackRequestRepository feedback;
    private final NotificationRepository notifications;
    private final Clock clock;

    public WorkspaceService(
            EmployeeService people,
            EmployeeRepository employees,
            CurrentUser currentUser,
            PerformancePlanRepository plans,
            ConversationRepository conversations,
            FeedbackRequestRepository feedback,
            NotificationRepository notifications,
            Clock clock
    ) {
        this.people = people;
        this.employees = employees;
        this.currentUser = currentUser;
        this.plans = plans;
        this.conversations = conversations;
        this.feedback = feedback;
        this.notifications = notifications;
        this.clock = clock;
    }

    public WorkspaceView personal(Integer selectedYear) {
        var me = people.current();
        int current = Year.now(clock).getValue();
        int year = selectedYear == null ? current : selectedYear;
        checkYear(year, current);
        var plan = plans.load(me.id(), year);
        var others = employees.findAllByOrderByNameAscIdAsc().stream()
                .filter(employee -> !employee.id().equals(me.id()))
                .toList();
        var coachees = others.stream()
                .filter(employee -> employee.coachedBy(me.id()))
                .map(this::person)
                .toList();
        var coach = me.getCoach() == null ? null : person(me.getCoach());
        return new WorkspaceView(person(me), me.jobGrade(), currentUser.admin(), coach,
                me.assignmentId(), current, year, plans.years(me.id()),
                plan.revision(), plan.draft().stream().map(GoalView::from).toList(),
                SentPlanView.from(plan.sharedWith(me.assignmentId())), discussions(me, year, false),
                exchanges(me.id(), year, false), others.stream().map(this::person).toList(),
                coachees, notices(me.id()));
    }

    public CoachingView coaching(UUID ownerId, int year) {
        var viewer = people.current();
        checkYear(year, Year.now(clock).getValue());
        var owner = people.find(ownerId);
        EmployeeService.require(owner.coachedBy(viewer.id()));
        var shared = plans.load(ownerId, year).sharedWith(owner.assignmentId());
        return new CoachingView(person(owner), year, SentPlanView.from(shared), discussions(owner, year, true),
                exchanges(ownerId, year, true));
    }

    private void checkYear(int year, int current) {
        if (year < 1 || year > current) {
            throw new IllegalArgumentException("Choose this year or an earlier year.");
        }
    }

    private EmployeeView person(Employee employee) {
        return new EmployeeView(employee.id(), employee.name());
    }

    private List<DiscussionView> discussions(Employee owner, int year, boolean coachView) {
        return conversations.findByOwnerAndYear(owner.id(), year).stream()
                .filter(c -> !coachView || c.active(owner))
                .map(c -> new DiscussionView(c.goalId(), c.actionId(), c.topic(), c.active(owner), c.comments()))
                .toList();
    }

    private List<FeedbackView> exchanges(UUID owner, int year, boolean coachView) {
        return feedback.forEmployee(owner, year).stream()
                .filter(r -> !coachView || (owner.equals(r.requester()) && r.answer() != null))
                .map(r -> {
                    boolean received = owner.equals(r.requester());
                    String name = received ? r.providerName() : people.find(r.requester()).name();
                    return new FeedbackView(r.id(), name, received, r.context(),
                            r.status(Year.now(clock).getValue()), r.answer());
                }).toList();
    }

    private List<NotificationView> notices(UUID recipient) {
        return notifications.findByRecipientOrderBySentAtDesc(recipient).stream()
                .map(n -> new NotificationView(n.id(), n.message(), n.sentAt()))
                .toList();
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void dismiss(UUID id) {
        notifications.deleteByRecipientAndId(people.current().id(), id);
    }
}
