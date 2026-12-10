### Fixed

- **`Text::dedent` strips only the leading whitespace every line shares.**
  - Before: `Text::dedent("\tx\n  y")` gave `x` / ` y`, removing a tab from one line and a space from the other.
  - Now: the text comes back unchanged, as in Python's `textwrap.dedent`.
