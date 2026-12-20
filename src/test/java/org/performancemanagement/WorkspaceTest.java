package org.performancemanagement;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;
import org.performancemanagement.application.service.EmployeeService;
import org.performancemanagement.application.port.CurrentUser;
import org.performancemanagement.application.port.EmployeeRepository;
import org.performancemanagement.domain.Employee;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Clock;
import java.time.Year;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = PerformanceManagementApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WorkspaceTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private EmployeeService people;

    @Autowired
    private EmployeeRepository employees;

    @Autowired
    private Clock clock;

    @Autowired
    private JsonMapper json;

    @Value("${journal.test-issuer}")
    private String issuer;

    private String prefix;
    private Employee alice;
    private Employee bob;
    private Employee carol;
    private int year;

    @BeforeEach
    void setUpEmployees() {
        prefix = UUID.randomUUID().toString();
        year = Year.now(clock).getValue();
        alice = enroll("Alice");
        bob = enroll("Bob");
        carol = enroll("Carol");
        enroll("Admin");
    }

    private Employee enroll(String name) {
        var identity = new CurrentUser.Identity(issuer, prefix + name);
        return people.onLogin(identity, name, name + "@example.test");
    }

    private RequestPostProcessor login(String name) {
        var roles = name.equals("Admin") ? List.of("journal-admin") : List.of();
        return oidcLogin().idToken(token -> token.claim("iss", issuer).subject(prefix + name)
                .claim("journal_roles", roles));
    }

    private JsonNode read(String user, String path) throws Exception {
        var response = mvc.perform(get(path).with(login(user))).andExpect(status().isOk())
                .andReturn().getResponse();
        return json.readTree(response.getContentAsByteArray());
    }

    private void write(String user, MockHttpServletRequestBuilder request, Object body) throws Exception {
        mvc.perform(request.with(login(user)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)))
                .andExpect(status().isNoContent());
    }

    private void assign(Employee coach) throws Exception {
        write("Admin", put("/api/admin/employees/{id}/coach", alice.id()), Map.of("coachId", coach.id()));
    }

    private String teamPage() {
        return "/api/coachees/" + alice.id() + "?year=" + year;
    }

    private String plan(String suffix) {
        return "/api/plans/" + year + "/" + suffix;
    }

    @Test
    void anonymousAndUnlinkedUsersAreDeniedAndWritesRequireCsrf() throws Exception {
        mvc.perform(get("/api/workspace")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/workspace").with(login("Unknown"))).andExpect(status().isForbidden());
        mvc.perform(put("/api/me/grade").with(login("Alice")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"jobGrade\":\"G2\"}")).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/employees").with(login("Bob"))).andExpect(status().isForbidden());
        write("Alice", put("/api/me/grade"), Map.of("jobGrade", "G2"));
        assertEquals("G2", read("Alice", "/api/workspace").get("jobGrade").asString());
        assertEquals(alice.id(), enroll("Alice").id());
    }

    @Test
    void coachOnlySeesASnapshotAndLosesAccessWhenReplaced() throws Exception {
        assign(bob);
        var draft = Map.of("title", "First goal", "type", "DEVELOPMENT",
                "actions", List.of(Map.of("description", "First action")));
        write("Alice", put(plan("draft")), Map.of("revision", 0, "goals", List.of(draft)));
        var personal = read("Alice", "/api/workspace");
        String assignment = personal.get("assignment").asString();
        assertTrue(read("Bob", teamPage()).get("sent").isNull());
        write("Alice", post(plan("submissions")), Map.of("revision", 1, "assignment", assignment));
        var visible = read("Bob", teamPage());
        assertFalse(visible.has("draft"));
        assertEquals("First goal", visible.at("/sent/goals/0/title").asString());
        assertEquals("Bob", read("Bob", "/api/workspace?employeeId=" + alice.id()).at("/me/name").asString());
        mvc.perform(get(teamPage()).with(login("Admin"))).andExpect(status().isForbidden());

        var comment = Map.of("owner", alice.id(), "assignment", assignment,
                "goalId", personal.at("/draft/0/id").asString(),
                "actionId", personal.at("/draft/0/actions/0/id").asString(), "message", "A note");
        write("Bob", post(plan("comments")), comment);
        write("Alice", post(plan("comments")), comment);
        ObjectNode updated = json.createObjectNode();
        updated.set("goals", personal.get("draft"));
        ((ObjectNode) updated.at("/goals/0")).put("title", "Private edit");
        var action = (ObjectNode) updated.at("/goals/0/actions/0");
        action.put("description", "Revised action");
        action.putObject("assessment").put("level", "ACHIEVED").put("reflection", "Private notes");
        updated.put("revision", 1);
        write("Alice", put(plan("draft")), updated);
        var beforeSend = read("Bob", teamPage());
        assertFalse(beforeSend.toString().contains("Private edit"));
        assertEquals("First action", beforeSend.at("/sent/goals/0/actions/0/description").asString());
        assertTrue(beforeSend.at("/sent/goals/0/actions/0/assessment").isNull());
        write("Alice", post(plan("submissions")), Map.of("revision", 2, "assignment", assignment));
        var afterSend = read("Bob", teamPage());
        assertEquals(2, afterSend.at("/discussions/0/comments").size());
        assertEquals(1, afterSend.at("/sent/goals").size());
        assertFalse(afterSend.at("/sent/goals/0").has("rowId"));
        var sharedAction = afterSend.at("/sent/goals/0/actions/0");
        assertEquals("Revised action", sharedAction.get("description").asString());
        assertEquals("Private notes", sharedAction.at("/assessment/reflection").asString());

        assign(carol);
        mvc.perform(get(teamPage()).with(login("Bob"))).andExpect(status().isForbidden());
        assertTrue(read("Carol", teamPage()).at("/discussions").isEmpty());
        assertTrue(read("Carol", teamPage()).get("sent").isNull());
        assertEquals(1, read("Alice", "/api/workspace").get("discussions").size());

        assign(bob);
        assertTrue(read("Bob", teamPage()).get("sent").isNull());
        assertTrue(read("Bob", teamPage()).get("discussions").isEmpty());
        assertEquals("Bob", read("Alice", "/api/workspace").at("/coach/name").asString());
    }

    @Test
    void deletionAndItsCommentsBecomeVisibleTogether() throws Exception {
        assign(bob);
        var draft = Map.of("title", "Temporary", "type", "PERFORMANCE", "actions", List.of());
        write("Alice", put(plan("draft")), Map.of("revision", 0, "goals", List.of(draft)));
        var personal = read("Alice", "/api/workspace");
        String assignment = personal.get("assignment").asString();
        write("Alice", post(plan("submissions")), Map.of("revision", 1, "assignment", assignment));
        write("Bob", post(plan("comments")), Map.of("owner", alice.id(), "assignment", assignment,
                "goalId", personal.at("/draft/0/id").asString(), "message", "A note"));
        write("Alice", put(plan("draft")), Map.of("revision", 1, "goals", List.of()));
        assertEquals(1, read("Bob", teamPage()).get("discussions").size());
        write("Alice", post(plan("submissions")), Map.of("revision", 2, "assignment", assignment));
        assertTrue(read("Bob", teamPage()).get("discussions").isEmpty());
        assertTrue(read("Bob", teamPage()).at("/sent/goals").isEmpty());
    }

    @Test
    void feedbackSurvivesAChangeOfCoachAndTheAuthorsDeparture() throws Exception {
        assign(bob);
        write("Alice", post("/api/feedback"), Map.of("recipients", List.of(carol.id()), "context", "Launch"));
        assertTrue(read("Bob", teamPage()).get("feedback").isEmpty());
        var id = read("Carol", "/api/workspace").at("/feedback/0/id").asString();
        var answer = Map.of("strengths", "Clear", "suggestions", "More detail");
        write("Carol", post("/api/feedback/{id}/responses", id), answer);
        assertEquals("Clear", read("Bob", teamPage()).at("/feedback/0/answer/strengths").asString());
        write("Alice", post("/api/feedback"), Map.of("recipients", List.of(carol.id()), "context", "A later project"));
        var dave = enroll("Dave");
        assign(dave);
        write("Admin", delete("/api/admin/employees/{id}", carol.id()), Map.of());
        assertTrue(employees.findById(carol.id()).isEmpty());
        assertEquals(1, read("Alice", "/api/workspace").get("feedback").size());
        mvc.perform(get("/api/workspace").with(login("Carol"))).andExpect(status().isForbidden());
        assertEquals("Carol", read("Dave", teamPage()).at("/feedback/0/name").asString());
        write("Admin", delete("/api/admin/employees/{id}", dave.id()), Map.of());
        assertTrue(read("Alice", "/api/workspace").get("coach").isNull());
    }
}
