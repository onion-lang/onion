// A single-page app with no build step: the server makes the client this imports.
import { api, ApiError } from "/api/client.js";
import { element } from "/dom.js";
import { openSheet } from "/sheet.js";

const app = document.querySelector("#app");
let close = () => {};

async function home() {
  document.title = "Sheets";
  const title = element("input", { name: "title", placeholder: "Name of a new sheet", ariaLabel: "Name of a new sheet" });
  const problem = element("p", { role: "alert" });
  const form = element("form", {}, title, element("button", { textContent: "Create" }));
  const list = element("ul");
  form.onsubmit = async (event) => {
    event.preventDefault();
    try {
      go(`/s/${(await api.post("/sheets", { body: { title: title.value } })).id}`);
    } catch (error) {
      if (!(error instanceof ApiError)) throw error;
      problem.textContent = error.message;
    }
  };
  app.replaceChildren(element("main", { className: "home" }, element("h1", { textContent: "Sheets" }), form, problem, list));
  list.append(...(await api.get("/sheets")).map((sheet) =>
    element("li", {}, element("a", { href: `/s/${sheet.id}`, textContent: sheet.title }))));
}

function show() {
  close();
  close = () => {};
  const id = location.pathname.match(/^\/s\/([^/]+)$/)?.[1];
  if (id) close = openSheet(app, id);
  else home();
}

function go(address) {
  history.pushState(null, "", address);
  show();
}

app.onclick = (event) => {
  const link = event.target.closest("a:not([download])");
  if (!link || event.metaKey || event.ctrlKey) return;
  event.preventDefault();
  go(link.href);
};
window.onpopstate = show;
show();
