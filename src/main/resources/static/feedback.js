import { escape, date, empty } from "./shared.js";

const questions = {
    strengths: "What do you appreciate about working with this colleague?",
    suggestions: "What could this colleague improve?",
    other: "Is there anything else you would like to share?"
};

function answerForm(id) {
    const fields = Object.entries(questions).map(([field, question]) => `
        <label>${question} ${field === "other" ? "(optional)" : ""}
            <textarea name="${field}" maxlength="3000" ${field === "other" ? "" : "required"}></textarea>
        </label>`).join("");
    return `<form data-answer="${id}">${fields}<button>Send feedback</button></form>`;
}

function card(request) {
    const answer = request.answer;
    const label = request.received ? "From" : "For";
    const text = answer ? Object.entries(questions).map(([key, question]) =>
        answer[key] ? `<h3>${question}</h3><p>${escape(answer[key])}</p>` : ""
    ).join("") : "";
    return `<article>
        <div class="bar">
            <strong>${label} ${escape(request.name)}</strong>
            <small>${answer ? date(answer.submittedAt) : request.status}</small>
        </div>
        <p>${escape(request.context)}</p>
        ${text}
        ${!request.received && request.status === "PENDING" ? answerForm(request.id) : ""}
    </article>`;
}

export function receivedFeedback(items) {
    return "<h2>Feedback received</h2>" + (items.map(card).join("") || empty("No feedback received this year."));
}

export function feedbackPage(data) {
    const choices = data.colleagues.map(person => `
        <label><input type="checkbox" name="recipients" value="${person.id}">${escape(person.name)}</label>
    `).join("");
    const request = choices ? `
        <article><details>
            <summary>Request feedback</summary>
            <form id="request">
                <fieldset><legend>Colleagues</legend>${choices}</fieldset>
                <label>Project or context (optional)<textarea name="context" maxlength="1000"></textarea></label>
                <button>Send requests</button>
            </form>
        </details></article>` : empty("Colleagues will appear here after their first sign-in.");

    function section(title, items) {
        return items.length ? `<h2>${title}</h2>${items.map(card).join("")}` : "";
    }
    const items = data.feedback;
    return (data.year === data.currentYear ? request : "")
        + section("Awaiting your response", items.filter(r => !r.received && r.status === "PENDING"))
        + receivedFeedback(items.filter(r => r.received && r.answer))
        + section("Feedback given", items.filter(r => !r.received && r.answer))
        + section("Requests you sent", items.filter(r => r.received && !r.answer))
        + section("Expired requests", items.filter(r => !r.received && r.status === "EXPIRED"));
}
