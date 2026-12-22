// A single-page app with no build step: the server makes the client this imports.
import { api, ApiError } from "/api/client.js";

const pages = {
  "/": { title: "All", shows: () => true },
  "/open": { title: "Open", shows: (todo) => !todo.done },
  "/done": { title: "Done", shows: (todo) => todo.done },
};
const app = document.querySelector("#app");
let todos = [];
let updates = 0;

function element(name, properties = {}, ...children) {
  const made = Object.assign(document.createElement(name), properties);
  made.append(...children);
  return made;
}

const problem = element("p", { role: "alert" });
const list = element("ul");
const nav = element("nav");
const title = element("input", { name: "title", placeholder: "What needs doing?" });
const form = element("form", {}, title, element("button", { textContent: "Add" }));
app.append(element("h1", { textContent: "Todos" }), nav, form, problem, list);

/** Runs a call, and shows what the server said if it refused. */
async function attempt(call) {
  problem.textContent = "";
  try {
    return await call();
  } catch (error) {
    if (!(error instanceof ApiError)) throw error;
    problem.textContent = error.message;
  }
}

function render() {
  const page = pages[location.pathname] ?? pages["/"];
  nav.replaceChildren(...Object.entries(pages).map(([href, { title }]) => {
    const link = element("a", { href, textContent: title });
    if (pages[href] === page) link.setAttribute("aria-current", "page");
    return link;
  }));
  list.replaceChildren(...todos.filter(page.shows).map((todo) => {
    const params = { id: todo.id };
    const box = element("input", { type: "checkbox", checked: todo.done, ariaLabel: todo.title });
    box.onchange = () => attempt(() => api.patch("/todos/:id", { params, body: { done: box.checked } }));
    const remove = element("button", { textContent: "Delete" });
    remove.onclick = () => attempt(() => api.delete("/todos/:id", { params }));
    return element("li", { className: todo.done ? "done" : "" },
      box, element("span", { textContent: todo.title }), remove);
  }));
}

form.onsubmit = async (event) => {
  event.preventDefault();
  if (await attempt(() => api.post("/todos", { body: { title: title.value } }))) form.reset();
};
nav.onclick = (event) => {
  if (!event.target.href || event.metaKey || event.ctrlKey) return;
  event.preventDefault();
  history.pushState(null, "", event.target.href);
  render();
};
window.onpopstate = render;

function show(latest) {
  updates++;
  todos = latest;
  render();
}
render();
// Changes made on any page arrive here, this page's own included. After a break, load afresh.
api.subscribe("/changes", show, {
  onOpen: async () => {
    const before = updates;
    const latest = await api.get("/todos");
    if (updates === before) show(latest); // unless a change arrived meanwhile
  },
});
