### Added

- **Editors can debug Onion programs: `onion-lsp --debug-adapter`.**
  - Breakpoints (with conditions and messages), stepping, variables, expressions and stops at exceptions, for scripts, `onion run` and `onion test`.
  - It speaks the Debug Adapter Protocol, so Neovim, Emacs and others can use it.

### Fixed

- **A JVM debugger can read `this` inside a lambda.** Before, asking for it failed with an internal error.
