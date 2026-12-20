import { escape, date, empty, options } from "./shared.js";
import { draftPage, submittedPage, openEditor, editDraft } from "./plan.js";
import { feedbackPage, receivedFeedback } from "./feedback.js";

const content = document.querySelector("#content");
const status = document.querySelector("#status");
const year = document.querySelector("#year");
const editor = document.querySelector("#editor");
let csrf;
let workspace;
let tab = "plan";
let coacheeId = "";
let busy = false;

async function api(path, method = "GET", data) {
    const headers = { Accept: "application/json" };
    if (method !== "GET") {
        headers[csrf.header] = csrf.value;
        headers["Content-Type"] = "application/json";
    }
    const response = await fetch("/api/" + path, { method, headers, body: JSON.stringify(data) });
    if (response.status === 401) {
        location.assign("/oauth2/authorization/keycloak");
        throw new Error("Please sign in again.");
    }
    if (!response.ok) {
        const problem = await response.json().catch(() => ({}));
        throw new Error(problem.detail || "Could not complete the request. Reload and try again.");
    }
    if (response.status !== 204) return response.json();
}

async function run(task) {
    if (busy) return;
    busy = true;
    status.textContent = "";
    status.className = "";
    document.body.setAttribute("aria-busy", "true");
    try {
        await task();
    } catch (error) {
        if (editor.open) document.querySelector("#formError").textContent = error.message;
        else {
            status.className = "error";
            status.textContent = error.message;
            status.scrollIntoView({ block: "nearest" });
        }
    } finally {
        busy = false;
        document.body.removeAttribute("aria-busy");
    }
}

async function load(message = "") {
    workspace = await api("workspace" + (year.value ? "?year=" + year.value : ""));
    const w = workspace;
    document.querySelector("#name").textContent = w.me.name;
    document.querySelector('[data-tab="admin"]').hidden = !w.admin;
    document.querySelector('[data-tab="notices"]').textContent = "Notifications (" + w.notices.length + ")";
    const years = new Set([w.currentYear, w.year, ...w.years]);
    // Coachees may have activity in years when the coach had no plan.
    if (w.coachees.length) {
        for (let y = w.currentYear - 1; y >= 2000; y--) years.add(y);
    }
    year.innerHTML = [...years].sort((a, b) => b - a).map(y =>
        `<option ${y === w.year ? "selected" : ""}>${y}</option>`).join("");
    if (!w.jobGrade && !message && tab !== "profile") tab = "profile";
    await render();
    status.textContent = message;
}

function profile() {
    return `<article><h2>${escape(workspace.me.name)}</h2>
        <form id="grade">
            <label>Job grade<input name="jobGrade" required maxlength="50" value="${escape(workspace.jobGrade)}"></label>
            <button>Save grade</button>
        </form></article>`;
}

async function team() {
    const members = workspace.coachees;
    if (!members.length) return empty("No coachees assigned.");
    if (!members.some(m => m.id === coacheeId)) coacheeId = members[0].id;
    const data = await api(`coachees/${coacheeId}?year=${workspace.year}`);
    return `<label class="no-print">Coachee<select id="coachee">${options(members, coacheeId)}</select></label>
        ${submittedPage(data, workspace.currentYear)}
        ${receivedFeedback(data.feedback)}`;
}

async function administration() {
    const people = await api("admin/employees");
    return people.map(person => `
        <article>
            <h2>${escape(person.name)}</h2><p>${escape(person.email)}</p>
            <form data-assign="${person.id}">
                <label>Coach<select name="coach">
                    <option value="">Unassigned</option>
                    ${options(people.filter(p => p.id !== person.id), person.coachId)}
                </select></label>
                <button>Save coach</button>
                ${person.id !== workspace.me.id ? `<button class="danger" type="button" data-remove="${person.id}">Delete employee</button>` : ""}
            </form>
        </article>`).join("");
}

function notifications() {
    return workspace.notices.map(n => `
        <article class="bar"><strong>${escape(n.message)}</strong>
            <time>${date(n.time)}</time><button class="quiet" data-dismiss="${n.id}">Dismiss</button>
        </article>`).join("") || empty("No new notifications.");
}

async function render() {
    content.replaceChildren();
    for (const button of document.querySelectorAll("nav button")) {
        if (button.dataset.tab === tab) {
            button.setAttribute("aria-current", "page");
            document.querySelector("#title").textContent = button.textContent;
        } else button.removeAttribute("aria-current");
    }
    const showYear = ["plan", "sent", "feedback", "team"].includes(tab);
    document.querySelector("#yearLabel").hidden = !showYear;
    document.querySelector("#print").hidden = !showYear;
    switch (tab) {
        case "plan": content.innerHTML = draftPage(workspace); break;
        case "sent": content.innerHTML = submittedPage(workspace, workspace.currentYear); break;
        case "feedback": content.innerHTML = feedbackPage(workspace); break;
        case "team": content.innerHTML = await team(); break;
        case "admin": content.innerHTML = await administration(); break;
        case "profile": content.innerHTML = profile(); break;
        case "notices": content.innerHTML = notifications(); break;
    }
}

function saveDraft(goals) {
    return api(`plans/${workspace.year}/draft`, "PUT", { revision: workspace.revision, goals });
}

document.querySelector("nav").onclick = event => {
    if (event.target.dataset.tab) run(async () => {
        tab = event.target.dataset.tab;
        await load();
    });
};
year.onchange = () => run(() => load());
content.onchange = event => {
    if (event.target.id === "coachee") run(async () => {
        coacheeId = event.target.value;
        await render();
    });
};
document.querySelector("#print").onclick = () => window.print();
document.querySelector("#cancel").onclick = () => editor.close();

content.onclick = event => {
    const button = event.target.closest("button");
    if (!button || button.type === "submit" && button.form) return;
    run(async () => handleButton(button));
};

async function handleButton(button) {
    const data = button.dataset;
    if (data.edit) {
        openEditor(workspace.draft, data.edit, data.action);
    } else if (data.delete && confirm("Delete this item from your draft? Its comments disappear when you send again.")) {
        await saveDraft(editDraft(workspace.draft, data.delete, data.action));
        await load("Draft updated.");
    } else if (button.id === "send" && confirm("Send all saved goals, actions and reflections to " + workspace.coach.name + "? This replaces your earlier submission.")) {
        await api(`plans/${workspace.year}/submissions`, "POST", {
            revision: workspace.revision, assignment: workspace.assignment
        });
        await load("Plan sent.");
    } else if (data.dismiss) {
        await api("notifications/" + data.dismiss, "DELETE");
        await load();
    } else if (data.remove && confirm("Disable their Keycloak login first. Permanently delete their profile and plans? Contributions to others remain named.")) {
        await api("admin/employees/" + data.remove, "DELETE");
        await load("Employee deleted.");
    }
}

document.addEventListener("submit", event => {
    const form = event.target;
    if (form.getAttribute("action") === "/logout") return;
    event.preventDefault();
    run(async () => {
        const values = new FormData(form);
        const fields = Object.fromEntries(values);
        const data = form.dataset;
        let message = "Saved.";
        if (form.id === "editForm") {
            await saveDraft(editDraft(workspace.draft, data.goal, data.action, fields));
            editor.close();
            message = "Draft saved.";
        } else if (form.id === "grade") {
            await api("me/grade", "PUT", fields);
            tab = "plan";
        } else if (form.id === "request") {
            await api("feedback", "POST", { recipients: values.getAll("recipients"), context: fields.context });
            message = "Feedback requested.";
        } else if (data.answer) {
            if (!confirm("Send your feedback? You cannot edit it afterwards.")) return;
            await api(`feedback/${data.answer}/responses`, "POST", fields);
            message = "Feedback sent.";
        } else if (data.assign) {
            await api(`admin/employees/${data.assign}/coach`, "PUT", { coachId: fields.coach || null });
        } else if (data.comment) {
            await api(`plans/${workspace.year}/comments`, "POST", {
                owner: data.owner, assignment: data.assignment, goalId: data.comment,
                actionId: data.action || null, message: fields.message
            });
        }
        await load(message);
    });
});

run(async () => {
    csrf = await api("csrf");
    const token = document.querySelector("#token");
    token.name = csrf.parameter;
    token.value = csrf.value;
    await load();
});
