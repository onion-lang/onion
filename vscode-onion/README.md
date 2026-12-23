# Onion Language for VS Code

Language support for the [Onion programming language](https://github.com/onion-lang/onion).

## Features

- **Syntax Highlighting** — TextMate-based highlighting for Onion source files
  (`.on`): keywords, types, strings with `#{}` interpolation, numbers,
  operators (including `as`, `?.`, `?:`, `!!`, `|>`, ranges), `match`/`case`, `do`/`yield` notation, records, enums, traits and instances,
  backtick-quoted identifiers, and scheme-prefixed raw literals (`re"…"`,
  `file"…"`, `http"…"`, and any prefix you define) — with `re"…"` bodies
  highlighted as regular expressions.

  Soft keywords (`tool`, `requires`, `ensures`, `invariant`, `history`, `shape`, `from`,
  `derive`, `match`) are recognised only where the compiler treats them as keywords, so
  a variable named `shape` stays a variable. The keyword set is checked against
  the compiler's own grammar on every build, so this list cannot silently fall
  behind the language.
- **Editor Configuration** — Comment toggling, bracket matching, auto-closing
  pairs, and indentation rules.

Syntax highlighting and editor configuration work out of the box with no
external dependencies — just install the extension and open a `.on` file.

### Optional: Language Server

The extension can also talk to an Onion language server (`onion-lsp`) for
richer features (diagnostics, completion, hover, outline) **if one is
installed**. The language server is not bundled and is still in development; the
extension detects its absence and runs in highlighting-only mode without
errors. When an `onion-lsp` executable is available it is picked up
automatically (see configuration below).

## Configuration

- `onion.serverPath`: Path to the Onion language server (`onion-lsp`). Leave
  empty to auto-discover via `ONION_HOME/bin/onion-lsp` or common install
  locations.
- `onion.trace.server`: Trace VS Code ↔ server communication (`off`,
  `messages`, `verbose`).

To enable the optional server, set `ONION_HOME` (so `$ONION_HOME/bin/onion-lsp`
resolves) or point `onion.serverPath` at the executable directly.

## Commands

- **Onion: Restart Language Server** — Restarts the language server (or reports
  that none was found).
- **Onion: Run Script** — Runs the current `.on` file with the Onion script runner.

## Feature Status

| Feature | Status |
|---------|--------|
| Syntax Highlighting | ✅ Supported |
| Editor Configuration (brackets, comments, indent) | ✅ Supported |
| Error Diagnostics | ✅ Supported with `onion-lsp` (the whole project, unsaved changes included) |
| Code Completion | ✅ Supported with `onion-lsp` (members by type, keywords, builtins, user-defined symbols) |
| Hover Documentation | ✅ Supported with `onion-lsp` (declarations, inferred types, doc comments) |
| Go to Definition | ✅ Supported with `onion-lsp` (across the project) |
| Find References, Highlights | ✅ Supported with `onion-lsp` (across the project, tests included) |
| Document Symbols / Outline | ✅ Supported with `onion-lsp` (classes, interfaces, methods, enums) |
| Workspace Symbols | ✅ Supported with `onion-lsp` (open documents and their projects) |
| Signature Help | ✅ Supported with `onion-lsp` (method signatures while typing calls) |
| Quick Fixes | ✅ Supported with `onion-lsp` (imports, misspelled names, null checks, missing cases and methods) |
| Inlay Hints | ✅ Supported with `onion-lsp` (inferred types, parameter names of literal arguments) |
| Rename Symbol | ✅ Supported with `onion-lsp` (by scope, across the project) |
| Run Script | ✅ Supported |

## Development

### Building the Extension

```bash
cd vscode-onion
npm ci
npm run compile
```

### Running in Development Mode

1. Open the `vscode-onion` folder in VS Code
2. Press F5 to launch the Extension Development Host
3. Open a `.on` file to test the extension

### Packaging

The extension is not on the Marketplace yet. Build it and install the file (Node.js 20 or later):

```bash
cd vscode-onion
npm ci
npm run package                                   # writes onion-lang-<version>.vsix
code --install-extension onion-lang-*.vsix
```

`npm test` loads the extension out of that `.vsix`.

## License

BSD-3-Clause — See the main Onion repository for full license details.
