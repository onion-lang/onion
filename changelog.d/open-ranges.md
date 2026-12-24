### Added

- **`xs[2..]` goes to the end and `xs[..2]` starts at 0**, on a String or a List. Before, both were syntax errors.
- **A text takes a regex literal.** `s.replaceAll(re"\d+") { m -> "<" + m[0] + ">" }`, `s.findAll(re"\d+")` and
  `s.matches(re"\w+")`. `s.map { c -> ... }` gives a list with an element for each character.
