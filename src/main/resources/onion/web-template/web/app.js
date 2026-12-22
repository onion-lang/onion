// The server makes this client from the records in src/app.on.
import { api, ApiError } from "/api/client.js";

const form = document.querySelector("form");
const problem = document.querySelector("[role=alert]");
const list = document.querySelector("ul");

/** Runs a call, then shows the todos as they are now, or what the server said. */
async function attempt(call) {
  problem.textContent = "";
  try {
    await call();
    render(await api.get("/todos"));
    return true;
  } catch (error) {
    if (!(error instanceof ApiError)) throw error;
    problem.textContent = error.message;
    return false;
  }
}

function render(todos) {
  list.replaceChildren(...todos.map((todo) => {
    const box = document.createElement("input");
    box.type = "checkbox";
    box.checked = todo.done;
    box.onchange = () => attempt(() => api.patch("/todos/:id", { params: { id: todo.id }, body: { done: box.checked } }));
    const label = document.createElement("label");
    label.append(box, todo.title);
    const item = document.createElement("li");
    item.append(label);
    return item;
  }));
}

form.onsubmit = async (event) => {
  event.preventDefault();
  if (await attempt(() => api.post("/todos", { body: { title: form.elements.title.value } }))) form.reset();
};

attempt(async () => {});
