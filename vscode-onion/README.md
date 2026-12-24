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

### With Onion Installed

Errors, completion, navigation, quick fixes and debugging come from `onion-lsp`, which is part of
Onion. When it is missing, the extension offers to install Onion as you open an `.on` file. That needs
no Java and no administrator. The command **Onion: Install Onion** does the same, and updates it.

The extension looks for `onion-lsp` in `ONION_HOME/bin`, on the `PATH` and in the usual install
locations.

## Debugging

Click in the margin to set a breakpoint, and press F5. No `launch.json` is needed:

- a file in a project's `src/` runs as `onion run`
- a file in a project's `tests/` runs as `onion test`
- any other file runs as a script

Add a `launch.json` to pass arguments or attach to a running program:

```json
{
  "version": "0.2.0",
  "configurations": [
    { "type": "onion", "request": "launch", "name": "Script", "program": "${file}", "args": ["--count", "3"] },
    { "type": "onion", "request": "launch", "name": "Tests", "command": "test", "cwd": "${workspaceFolder}" },
    { "type": "onion", "request": "attach", "name": "Attach", "port": 5005 }
  ]
}
```

[Every key, and what the debugger can do](https://onion-lang.org/tools/language-server/#debugging).
Debugging needs an Onion release after 0.170.0.

## Configuration

- `onion.serverPath`: Path to `onion-lsp`. Leave empty to let the extension find it.
- `onion.trace.server`: Trace VS Code ↔ server communication (`off`,
  `messages`, `verbose`).

## Commands

- **Onion: Install Onion** — Installs Onion, or updates it, in a terminal.
- **Onion: Restart Language Server** — Restarts the language server (or reports
  that none was found).
- **Onion: Run Script** — Runs the current `.on` file with the Onion script runner.
- **Onion: Debug File** — Debugs the current `.on` file, as F5 does without a `launch.json`.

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
| Debugging | ✅ Supported with `onion-lsp` (scripts, projects and tests) |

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

The extension is not on the Marketplace yet. The Onion distribution has it as `editors/onion-lang.vsix`.
To build it yourself (Node.js 20 or later):

```bash
cd vscode-onion
npm ci
npm run package                                   # writes onion-lang-<version>.vsix
code --install-extension onion-lang-*.vsix
```

`npm test` loads the extension out of that `.vsix`.

## License

BSD-3-Clause — See the main Onion repository for full license details.
