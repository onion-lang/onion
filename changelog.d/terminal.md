### Added

- **`Terminal` asks questions, colours text and shows progress.**
  - `Terminal::ask("Port?") { s -> s.toIntOrNull() }`, `confirm`, `choose` and `password` ask again until the answer fits.
  - `Terminal::green("ok")` colours at a terminal only, and respects `NO_COLOR`. `Text::table` still lines up.
  - `Terminal::progress("Copying", files) { f -> copy(f) }` draws a bar, and nothing in CI.
