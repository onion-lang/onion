// Places and blocks. The rules match src/grid.on: the server and the page must agree on
// where a cell is once rows or columns were put in or taken out.

export const columnName = (column) =>
  column < 0 ? "" : columnName(Math.floor(column / 26) - 1) + String.fromCharCode(65 + (column % 26));
export const cellName = (row, column) => columnName(column) + (row + 1);
export const key = (row, column) => row * 1000 + column;

/** Where a line is after a move; null when it was taken out. */
export function movedLine(move, line) {
  if (line < move.at) return line;
  if (move.count < 0 && line < move.at - move.count) return null;
  return line + move.count;
}

export function movedCells(move, cells) {
  const out = new Map();
  for (const cell of cells.values()) {
    const row = move.rows ? movedLine(move, cell.row) : cell.row;
    const column = move.rows ? cell.column : movedLine(move, cell.column);
    if (row !== null && column !== null) out.set(key(row, column), { ...cell, row, column });
  }
  return out;
}

/** A block after a move. One that is gone leaves the cell that took its place. */
export function movedArea(move, area, size) {
  const [from, to] = move.rows ? ["top", "bottom"] : ["left", "right"];
  const last = (move.rows ? size.rows : size.columns) - 1;
  let low = movedLine(move, area[from]) ?? move.at;
  let high = movedLine(move, area[to]) ?? move.at - 1;
  if (low > high) low = high = move.at;
  return { ...area, [from]: Math.min(low, last), [to]: Math.min(high, last) };
}

/** Text of a block as other spreadsheets put it on the clipboard, and back. */
export const toTsv = (rows) =>
  rows.map((row) => row.map((text) => (/[\t\n"]/.test(text) ? `"${text.replaceAll('"', '""')}"` : text)).join("\t")).join("\n");

export function fromTsv(text) {
  const rows = [[]];
  const pattern = /(?:"((?:[^"]|"")*)"(?=[\t\r\n]|$)|([^\t\r\n]*))(\t|\r?\n|\r|$)/gy;
  while (pattern.lastIndex < text.length || !rows.at(-1).length) {
    const [whole, quoted, plain, end] = pattern.exec(text);
    rows.at(-1).push(quoted?.replaceAll('""', '"') ?? plain);
    if (end !== "\t" && end !== "" && pattern.lastIndex < text.length) rows.push([]);
    else if (end === "\t" && pattern.lastIndex === text.length) rows.at(-1).push("");
    if (!whole || pattern.lastIndex === text.length) break;
  }
  return rows;
}
