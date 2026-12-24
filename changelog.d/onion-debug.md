### Added

- **`onion debug` shows the variables of a running program in one report, without stepping.**
  - An uncaught exception comes with the variables of every call; `--at 7` and `--at "total if n > 3"` report at a place.
  - `--trace total` follows a function line by line, with what each line changed.
  - A program that hangs is stopped and shown as it stands, with the owner of a contended lock.
- **`onion mcp` has a `debug` tool,** so an AI agent can look inside a program instead of adding `println`.

### Fixed

- **A debugger names the right line for the last statement of a function or script.** Before, a call there showed the line of its declaration, often line 1.
