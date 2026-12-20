// Treat all names and user-entered text as plain text, including in form fields.
export function escape(value) {
    return String(value ?? "").replaceAll("&", "&amp;").replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;").replaceAll('"', "&quot;").replaceAll("'", "&#39;");
}

export function date(value) {
    return new Date(value).toLocaleString(undefined, { dateStyle: "medium", timeStyle: "short" });
}

export function empty(message) {
    return `<article class="muted">${escape(message)}</article>`;
}

export function options(items, selected) {
    return items.map(item =>
        `<option value="${item.id}" ${item.id === selected ? "selected" : ""}>${escape(item.name)}</option>`
    ).join("");
}
