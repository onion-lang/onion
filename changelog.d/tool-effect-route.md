### Changed

- **E0077 shows the calls that lead to an undeclared effect.**
  - Before: `calling app.Scanner.files`, though a call inside `files` was the cause.
  - Now: `calling app.Scanner.files -> onion.Files::walk`.

### Fixed

- **`Files::walk` needs only `read` in a tool.** It was missing from the effect table, so a tool
  that used it had to declare `unknown`.
