// One open sheet. The server decides what the sheet holds. The page shows a change at once,
// sends it with the revision it was made against, and shows what the server answers to all.
import { api, ApiError } from "/api/client.js";
import { element } from "/dom.js";
import { cellName, columnName, fromTsv, key, movedArea, movedCells, movedLine, toTsv } from "/grid.js";

const ROW = 24, COLUMN = 104, SIDE = 48;
const COLORS = ["#c2410c", "#0e7490", "#7e22ce", "#15803d", "#be185d", "#1d4ed8", "#a16207", "#475569"];
const colorOf = (number) => COLORS[number % COLORS.length];
const isMac = navigator.platform.startsWith("Mac");

export function openSheet(app, id) {
  // Tells this page from others, and lets nobody else act in its name.
  const page = Array.from(crypto.getRandomValues(new Uint8Array(16)), (b) => b.toString(16).padStart(2, "0")).join("");
  const params = { id };
  const people = new Map();
  let size = { rows: 0, columns: 0 };
  let you = 0;
  let revision = 0;
  let cells = new Map();
  /** The cell the keys go to, and the corner the selection reaches to from there. */
  let active = { row: 0, column: 0 };
  let corner = { row: 0, column: 0 };
  /** What is being typed, and the place and revision it was begun at. */
  let editing = null;
  let copied = null;
  let closed = false;
  let connected = false;

  // ---- The page ----

  const title = element("h1");
  const name = element("input", { className: "name", ariaLabel: "Your name", maxLength: 30 });
  name.value = localStorage.getItem("name") || `Guest ${100 + Math.floor(Math.random() * 900)}`;
  const others = element("ul", { className: "people", ariaLabel: "People here" });
  const status = element("p", { role: "status", className: "status" });
  const button = (textContent, onclick) => element("button", { type: "button", textContent, onclick });
  const where = element("output", { className: "where" });
  const bar = element("input", { className: "bar", ariaLabel: "Contents of the cell", autocomplete: "off", spellcheck: false });
  const editor = element("input", { className: "editor", ariaLabel: "Cell", autocomplete: "off", spellcheck: false });
  const selection = element("div", { className: "selection" });
  const marks = element("div");
  const heads = element("div", { className: "heads" });
  const board = element("div", { className: "board" }, heads, marks, selection, editor);
  const view = element("div", { className: "view" }, board);
  const lines = new Map();
  app.replaceChildren(element("div", { className: "sheet" },
    element("header", {}, element("a", { href: "/", textContent: "Sheets" }), title, status, others, name),
    element("div", { className: "tools" },
      button("Undo", () => send("/sheets/:id/undo", { page })),
      button("Redo", () => send("/sheets/:id/redo", { page })),
      button("Insert row", () => shift(true, 1)),
      button("Delete row", () => shift(true, -1)),
      button("Insert column", () => shift(false, 1)),
      button("Delete column", () => shift(false, -1)),
      element("a", { href: `/api/sheets/${encodeURIComponent(id)}/csv`, download: "", textContent: "Download CSV" })),
    element("div", { className: "formula" }, where, bar),
    view));

  const area = () => ({
    top: Math.min(active.row, corner.row), left: Math.min(active.column, corner.column),
    bottom: Math.max(active.row, corner.row), right: Math.max(active.column, corner.column),
  });
  const textAt = (row, column) => cells.get(key(row, column))?.text ?? "";

  function place(box, block) {
    box.style.transform = `translate(${SIDE + block.left * COLUMN}px, ${ROW + block.top * ROW}px)`;
    box.style.width = `${(block.right - block.left + 1) * COLUMN}px`;
    box.style.height = `${(block.bottom - block.top + 1) * ROW}px`;
  }

  function fill(box, cell) {
    box.textContent = cell?.shown ?? "";
    box.className = `cell ${cell?.kind ?? "blank"}`;
    box.title = cell?.kind === "error" ? cell.text : "";
  }

  /** Only the rows in sight are in the document. */
  function drawRows(afresh = false) {
    if (afresh) {
      for (const line of lines.values()) line.remove();
      lines.clear();
    }
    const from = Math.max(0, Math.floor(view.scrollTop / ROW) - 10);
    const to = Math.min(size.rows, Math.ceil((view.scrollTop + view.clientHeight) / ROW) + 10);
    for (const [row, line] of lines) {
      if (row < from || row >= to) {
        line.remove();
        lines.delete(row);
      }
    }
    for (let row = from; row < to; row++) {
      if (lines.has(row)) continue;
      const line = element("div", { className: "line" }, element("div", { className: "side", textContent: row + 1 }));
      line.style.transform = `translateY(${ROW + row * ROW}px)`;
      line.dataset.row = row;
      for (let column = 0; column < size.columns; column++) {
        const box = element("div");
        fill(box, cells.get(key(row, column)));
        line.append(box);
      }
      lines.set(row, line);
      board.append(line);
    }
  }

  function drawCell(row, column) {
    const box = lines.get(row)?.children[column + 1];
    if (box) fill(box, cells.get(key(row, column)));
  }

  function drawSelection() {
    const block = area();
    place(selection, block);
    const spot = editing ?? active;
    place(editor, { top: spot.row, bottom: spot.row, left: spot.column, right: spot.column });
    editor.classList.toggle("open", editing !== null);
    where.textContent = cellName(active.row, active.column);
    if (!editing) {
      editor.value = "";
      if (document.activeElement !== bar) bar.value = textAt(active.row, active.column);
    }
  }

  function drawPeople() {
    const there = [...people.values()].filter((person) => person.number !== you);
    others.replaceChildren(...there.map((person) => {
      const badge = element("li", { textContent: person.name });
      badge.style.background = colorOf(person.number);
      return badge;
    }));
    marks.replaceChildren(...there.map((person) => {
      const mark = element("div", { className: "mark" }, element("span", { textContent: person.name }));
      mark.style.setProperty("--color", colorOf(person.number));
      mark.classList.toggle("top", person.selected.top === 0);
      if (person.typing) mark.append(element("b", { textContent: person.typing }));
      place(mark, person.selected);
      return mark;
    }));
  }

  function reveal({ row, column }) {
    const top = row * ROW, left = column * COLUMN;
    if (top < view.scrollTop) view.scrollTop = top;
    else if (top + 2 * ROW > view.scrollTop + view.clientHeight) view.scrollTop = top + 2 * ROW - view.clientHeight;
    if (left < view.scrollLeft) view.scrollLeft = left;
    else if (left + COLUMN + SIDE > view.scrollLeft + view.clientWidth) view.scrollLeft = left + COLUMN + SIDE - view.clientWidth;
  }

  // ---- What the server says ----

  function receive(event) {
    switch (event.type) {
      case "Welcome": opened(event); break;
      case "Changed": changed(event); break;
      case "Present": people.set(event.person.number, event.person); break;
      case "Left": people.delete(event.number); break;
    }
    if (event.type !== "Changed" || event.moved) drawPeople();
    drawSelection();
  }

  function opened(welcome) {
    connected = true;
    revision = welcome.revision;
    size = { rows: welcome.rows, columns: welcome.columns };
    you = welcome.you;
    document.title = title.textContent = welcome.title;
    cells = new Map(welcome.cells.map((cell) => [key(cell.row, cell.column), cell]));
    people.clear();
    for (const other of welcome.people) people.set(other.number, other);
    board.style.width = `${SIDE + size.columns * COLUMN}px`;
    board.style.height = `${ROW + size.rows * ROW}px`;
    heads.replaceChildren(element("div", { className: "side" }),
      ...Array.from({ length: size.columns }, (_, column) => element("div", { textContent: columnName(column) })));
    drawRows(true);
    tellWhere();
  }

  function changed(change) {
    const { moved } = change;
    revision = change.revision;
    if (moved) {
      cells = movedCells(moved, cells);
      for (const other of people.values()) other.selected = movedArea(moved, other.selected, size);
      const block = (at) => movedArea(moved, { top: at.row, bottom: at.row, left: at.column, right: at.column }, size);
      const follow = (at) => ({ row: block(at).top, column: block(at).left });
      active = follow(active);
      corner = follow(corner);
      if (editing) Object.assign(editing, follow(editing));
      copied = null;
      drawRows(true);
    }
    for (const cell of change.cells) {
      if (cell.text === "") cells.delete(key(cell.row, cell.column));
      else cells.set(key(cell.row, cell.column), cell);
      drawCell(cell.row, cell.column);
    }
  }

  let stop = () => {};
  function listen() {
    stop();
    stop = api.subscribe("/sheets/:id/events", receive, {
      params,
      query: { page, name: name.value },
      onOpen: () => say(""),
      onLost: () => {
        connected = false;
        say("Connection lost. Trying again.");
      },
    });
  }

  let quiet;
  function say(text, forMs = 0) {
    clearTimeout(quiet);
    status.textContent = text;
    if (forMs) quiet = setTimeout(() => say(""), forMs);
  }

  // ---- What this page does ----

  /** One request at a time, so that they arrive in the order they were made. */
  let sending = Promise.resolve();
  function send(path, body) {
    sending = sending.then(() => post(path, body)).catch((error) => {
      if (closed) return;
      say(error instanceof ApiError ? error.message : "Not done: the server cannot be reached.", 6000);
      // What was shown early may be wrong now. Opening the sheet again puts it right.
      if (body.cells || body.source) listen();
    });
  }

  /** Text waits until the sheet is open again. Its revision says what it was typed against. */
  async function post(path, body) {
    while (true) {
      while (!connected && !closed) await new Promise((done) => setTimeout(done, 200));
      try {
        return await api.post(path, { params, body });
      } catch (error) {
        if (error instanceof ApiError || !body.cells || closed) throw error;
        connected = false;
        listen(); // says when the server is back
      }
    }
  }

  /** Where this page is, often enough to follow and never more than one request at a time. */
  let telling = false, toldLast = "";
  async function tellWhere() {
    if (telling) return;
    telling = true;
    await new Promise((done) => setTimeout(done, 60));
    const typing = editing ? editing.input.value : null;
    const now = JSON.stringify([name.value, area(), typing, you]);
    try {
      if (now !== toldLast) await api.post("/sheets/:id/here", { params, body: { page, revision, name: name.value, selected: area(), typing } });
      toldLast = now;
    } catch { /* the next move says it again */ }
    telling = false;
    if (now !== JSON.stringify([name.value, area(), editing ? editing.input.value : null, you])) tellWhere();
  }

  function put(puts, since = revision) {
    if (puts.length) send("/sheets/:id/edit", { page, revision: since, cells: puts });
  }

  function shift(rows, sign) {
    finish();
    const block = area();
    const [at, end] = rows ? [block.top, block.bottom] : [block.left, block.right];
    send("/sheets/:id/shift", { page, revision, move: { rows, at, count: sign * (end - at + 1) } });
    editor.focus();
  }

  function select(to, extend = false) {
    corner = {
      row: Math.max(0, Math.min(size.rows - 1, to.row)),
      column: Math.max(0, Math.min(size.columns - 1, to.column)),
    };
    if (!extend) active = corner;
    drawSelection();
    reveal(corner);
    tellWhere();
  }

  function begin(input, value) {
    editing = { ...active, begun: { ...active, revision }, input };
    if (value !== undefined) input.value = value;
    (input === editor ? bar : editor).value = input.value;
    drawSelection();
    tellWhere();
  }

  /**
   * Ends typing. The text goes to the place it was begun at with the revision of that moment,
   * and the server carries it to where that cell is by now.
   */
  function finish(keep = true) {
    if (!editing) return;
    const { begun, input, row, column } = editing;
    const text = input.value;
    editing = null;
    if (keep && text !== textAt(row, column)) {
      if (begun.revision === revision) {
        if (text === "") cells.delete(key(row, column));
        else cells.set(key(row, column), { row, column, text, shown: text, kind: "waiting" });
        drawCell(row, column);
      }
      put([{ row: begun.row, column: begun.column, text }], begun.revision);
    }
    editor.focus();
    drawSelection();
    tellWhere();
  }

  const blockOf = (block, value) => Array.from({ length: block.bottom - block.top + 1 }, (_, down) =>
    Array.from({ length: block.right - block.left + 1 }, (_, across) => value(block.top + down, block.left + across)));

  function clear() {
    put(blockOf(area(), (row, column) => ({ row, column, text: "" })).flat().filter((cell) => textAt(cell.row, cell.column)));
  }

  function paste(text) {
    const block = area();
    if (copied && copied.text === text.replaceAll("\r\n", "\n")) {
      const height = copied.area.bottom - copied.area.top, width = copied.area.right - copied.area.left;
      send("/sheets/:id/fill", { page, revision, source: copied.area, target: {
        ...block,
        bottom: Math.min(size.rows - 1, Math.max(block.bottom, block.top + height)),
        right: Math.min(size.columns - 1, Math.max(block.right, block.left + width)),
      } });
      return;
    }
    const rows = fromTsv(text.replace(/\r?\n$/, ""));
    const puts = rows.flatMap((row, down) => row.map((one, across) =>
      ({ row: block.top + down, column: block.left + across, text: one.slice(0, 1000) })));
    put(puts.filter((cell) => cell.row < size.rows && cell.column < size.columns));
    corner = {
      row: Math.min(size.rows - 1, block.top + rows.length - 1),
      column: Math.min(size.columns - 1, block.left + Math.max(...rows.map((row) => row.length)) - 1),
    };
    active = { row: block.top, column: block.left };
    drawSelection();
  }

  // ---- Keys and pointer ----

  const step = (at, row, column) => ({ row: at.row + row, column: at.column + column });

  function onKey(event) {
    if (event.isComposing) return; // an input method is still choosing the characters
    const command = isMac ? event.metaKey : event.ctrlKey;
    const back = event.shiftKey ? -1 : 1;
    if (event.key === "Enter" || event.key === "Tab") {
      finish();
      select(event.key === "Enter" ? step(active, back, 0) : step(active, 0, back));
    } else if (event.key === "Escape" && editing) {
      finish(false);
    } else if (editing || event.target === bar) {
      return;
    } else if (command && event.key.toLowerCase() === "z") {
      send(event.shiftKey ? "/sheets/:id/redo" : "/sheets/:id/undo", { page });
    } else if (command && event.key.toLowerCase() === "y") {
      send("/sheets/:id/redo", { page });
    } else if (command && event.key.toLowerCase() === "d") {
      const block = area();
      if (block.bottom > block.top) {
        send("/sheets/:id/fill", { page, revision, source: { ...block, bottom: block.top }, target: { ...block, top: block.top + 1 } });
      }
    } else if (command && event.key.toLowerCase() === "a") {
      active = { row: 0, column: 0 };
      corner = { row: size.rows - 1, column: size.columns - 1 };
      drawSelection();
      tellWhere();
    } else if (event.key === "F2") {
      begin(editor, textAt(active.row, active.column));
    } else if (event.key === "Delete" || event.key === "Backspace") {
      clear();
    } else {
      const tall = Math.max(1, Math.floor(view.clientHeight / ROW) - 2);
      const [down, across] = {
        ArrowUp: [-1, 0], ArrowDown: [1, 0], ArrowLeft: [0, -1], ArrowRight: [0, 1],
        PageUp: [-tall, 0], PageDown: [tall, 0], Home: [command ? -size.rows : 0, -size.columns],
      }[event.key] ?? [];
      if (down === undefined) return;
      select(step(event.shiftKey ? corner : active, down, across), event.shiftKey);
    }
    event.preventDefault();
  }
  editor.onkeydown = bar.onkeydown = onKey;
  // Typing on a selected cell replaces it. The input always has the focus, so an input method works too.
  editor.oninput = bar.oninput = (event) => {
    if (!editing) begin(event.target);
    else {
      (editing.input === editor ? bar : editor).value = editing.input.value;
      tellWhere();
    }
  };
  bar.onblur = () => { if (editing?.input === bar) finish(); };

  editor.oncopy = editor.oncut = (event) => {
    if (editing) return;
    event.preventDefault();
    const block = area();
    const text = toTsv(blockOf(block, (row, column) => cells.get(key(row, column))?.shown ?? ""));
    event.clipboardData.setData("text/plain", text);
    // Pasted here again, it brings its formulas; elsewhere, its values.
    copied = event.type === "copy" ? { area: block, text } : null;
    if (event.type === "cut") clear();
  };
  editor.onpaste = (event) => {
    if (editing) return;
    event.preventDefault();
    paste(event.clipboardData.getData("text/plain"));
  };

  function spotAt(event) {
    const box = board.getBoundingClientRect();
    return {
      row: Math.floor((event.clientY - box.top) / ROW) - 1,
      column: Math.floor((event.clientX - box.left - SIDE) / COLUMN),
    };
  }
  let dragging = false;
  board.onpointerdown = (event) => {
    if (event.target === editor && editing) return;
    if (event.button !== 0) return;
    event.preventDefault();
    const spot = spotAt(event);
    if (event.target.closest(".heads")) {
      finish();
      if (spot.column < 0) return;
      active = { row: 0, column: event.shiftKey ? active.column : spot.column };
      corner = { row: size.rows - 1, column: spot.column };
    } else if (event.target.closest(".side")) {
      finish();
      active = { row: event.shiftKey ? active.row : spot.row, column: 0 };
      corner = { row: spot.row, column: size.columns - 1 };
    } else {
      const input = editing?.input;
      // In the middle of a formula, a click names the cell.
      if (input && /^=(.*[-+*/^&=<>(,:])?\s*$/.test(input.value.slice(0, input.selectionStart))) {
        input.setRangeText(cellName(spot.row, spot.column), input.selectionStart, input.selectionEnd, "end");
        input.dispatchEvent(new Event("input"));
        return;
      }
      finish();
      dragging = true;
      select(spot, event.shiftKey);
    }
    editor.focus({ preventScroll: true });
    drawSelection();
    tellWhere();
  };
  board.onpointermove = (event) => {
    if (!dragging) return;
    const spot = spotAt(event);
    if (spot.row !== corner.row || spot.column !== corner.column) select(spot, true);
  };
  const release = () => { dragging = false; };
  window.addEventListener("pointerup", release);
  board.ondblclick = () => { if (!editing) begin(editor, textAt(active.row, active.column)); };
  view.onscroll = () => drawRows();
  const resized = new ResizeObserver(() => drawRows());
  resized.observe(view);
  name.onchange = () => {
    localStorage.setItem("name", name.value);
    tellWhere();
  };

  listen();
  editor.focus();
  return () => {
    closed = true;
    stop();
    resized.disconnect();
    window.removeEventListener("pointerup", release);
  };
}
