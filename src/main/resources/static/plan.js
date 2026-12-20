import { escape, date, empty } from "./shared.js";

const levels = {
    ACHIEVED: "Achieved",
    PARTIALLY_ACHIEVED: "Partially achieved",
    NOT_ACHIEVED: "Not achieved"
};

function assessment(item) {
    const review = item.assessment;
    if (!review?.level && !review?.reflection) return "";
    return `<div class="assessment">
        <strong>${levels[review.level] || "Reflection"}</strong>
        <p>${escape(review.reflection)}</p>
    </div>`;
}

function editButtons(goal, action = "") {
    return `<button class="quiet" data-edit="${goal}" data-action="${action}">Edit</button>
            <button class="danger" data-delete="${goal}" data-action="${action}">Delete</button>`;
}

function goalCard(goal, editable, discussion) {
    const actions = goal.actions.map(action => `
        <div class="action">
            <div class="bar">
                <strong>${escape(action.description)}</strong>
                ${editable ? editButtons(goal.id, action.id) : ""}
            </div>
            ${assessment(action)}
            ${discussion(goal.id, action.id)}
        </div>`).join("");

    return `<article>
        <small>${goal.type === "PERFORMANCE" ? "Performance" : "Development"}</small>
        <div class="bar">
            <h2>${escape(goal.title)}</h2>
            ${editable ? editButtons(goal.id) : ""}
        </div>
        <p>${escape(goal.description)}</p>
        ${assessment(goal)}
        ${discussion(goal.id, null)}
        ${actions ? "<h3>Actions</h3>" + actions : ""}
        ${editable ? `<button class="quiet" data-edit="${goal.id}" data-action="new">Add action</button>` : ""}
    </article>`;
}

export function draftPage(data) {
    const editable = data.year === data.currentYear;
    const canSend = data.coach && (data.draft.length || data.sent) && data.sent?.revision !== data.revision;
    let message = data.coach ? "Your draft is private until you send it." : "No coach assigned. Your plan stays private.";
    if (data.sent) {
        message = data.sent.revision === data.revision
            ? "Your coach has this version." : "Changes are private until you send again.";
    }
    return `<div class="bar banner">
        <div><strong>${escape(data.me.name)} · ${data.year}</strong>
            <p>${editable ? message : "This year is closed."}</p>
            ${data.coach ? "Coach · " + escape(data.coach.name) : ""}
        </div>
        ${editable ? '<button data-edit="new" class="quiet">Add goal</button>' : ""}
        ${editable && canSend ? '<button id="send">Send to coach</button>' : ""}
    </div>
    ${data.draft.map(goal => goalCard(goal, editable, () => "")).join("") || empty("No goals for this year.")}`;
}

function messages(thread) {
    return thread.comments.map(c => `
        <blockquote>
            <strong>${escape(c.author)}</strong> · <time>${date(c.time)}</time>
            <p>${escape(c.message)}</p>
        </blockquote>`).join("");
}

export function submittedPage(data, currentYear) {
    const asCoach = Boolean(data.coachee);
    const owner = data.coachee || data.me;
    const history = data.discussions.filter(thread => !thread.current);
    const previous = history.map(t => `<article><h3>${escape(t.topic)}</h3>${messages(t)}</article>`).join("");

    function discussion(goalId, actionId) {
        const thread = data.discussions.find(t => t.current && t.goalId === goalId && t.actionId === actionId);
        const canPost = data.year === currentYear && (asCoach || thread);
        const form = canPost ? `
            <details><summary>${thread ? "Reply" : "Comment"}</summary>
                <form data-comment="${goalId}" data-action="${actionId || ""}"
                      data-owner="${owner.id}" data-assignment="${data.sent.assignment}">
                    <label>Message<textarea name="message" maxlength="3000" required></textarea></label>
                    <button>Post</button>
                </form>
            </details>` : "";
        return (thread ? messages(thread) : "") + form;
    }

    return `<h2>${escape(owner.name)} · ${data.year}</h2>
        ${data.sent ? `<p>Sent ${date(data.sent.sentAt)}</p>` : ""}
        ${data.sent?.goals.map(goal => goalCard(goal, false, discussion)).join("") || empty("No goals shared.")}
        ${history.length ? "<h2>Previous conversations</h2>" + previous : ""}`;
}

export function openEditor(draft, goalId, actionId) {
    const goal = draft.find(g => g.id === goalId);
    const item = actionId ? goal.actions.find(a => a.id === actionId) : goal;
    const editor = document.querySelector("#editor");
    const form = document.querySelector("#editForm");
    form.dataset.goal = goalId;
    form.dataset.action = actionId || "";
    document.querySelector("#formError").textContent = "";
    document.querySelector("#editorTitle").textContent =
        (item ? "Edit " : "Add ") + (actionId ? "action" : "goal");

    const goalFields = `
        <label>Goal type<select name="type">
            <option value="PERFORMANCE">Performance</option>
            <option value="DEVELOPMENT" ${item?.type === "DEVELOPMENT" ? "selected" : ""}>Development</option>
        </select></label>
        <label>Title<input name="title" maxlength="180" required value="${escape(item?.title)}"></label>`;
    const choices = Object.entries(levels).map(([key, label]) =>
        `<option value="${key}" ${item?.assessment?.level === key ? "selected" : ""}>${label}</option>`
    ).join("");
    document.querySelector("#fields").innerHTML = `
        ${actionId ? "" : goalFields}
        <label>Description<textarea name="description" ${actionId ? 'required maxlength="500"' : 'maxlength="3000"'}>${escape(item?.description)}</textarea></label>
        <label>Achievement<select name="level"><option value="">Not assessed</option>${choices}</select></label>
        <label>Reflection<textarea name="reflection" maxlength="3000">${escape(item?.assessment?.reflection)}</textarea></label>`;
    editor.showModal();
}

// Work on a copy so that a failed save never changes the displayed plan.
export function editDraft(original, goalId, actionId, fields) {
    const draft = structuredClone(original);
    const goal = draft.find(g => g.id === goalId);
    const items = actionId ? goal.actions : draft;
    const id = actionId || goalId;
    const index = items.findIndex(item => item.id === id);
    if (!fields) {
        if (index >= 0) items.splice(index, 1);
        return draft;
    }
    const updated = {
        id: index < 0 ? null : id,
        description: fields.description,
        assessment: { level: fields.level || null, reflection: fields.reflection }
    };
    if (!actionId) {
        updated.title = fields.title;
        updated.type = fields.type;
        updated.actions = goal?.actions || [];
    }
    if (index < 0) items.push(updated);
    else items[index] = updated;
    return draft;
}
