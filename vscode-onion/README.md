# Onion for VS Code

Write, run and debug [Onion](https://onion-lang.org), a statically typed language for the JVM.

```onion
record Point(x: Int, y: Int)

val points = [new Point(1, 2), new Point(3, 4)]
println("total: #{points.sumBy { p -> p.x() }}")
```

## Start

1. Install this extension and open an `.on` file.
2. Choose **Install Onion** when it offers to. That needs no Java and no administrator.
3. Click in the margin to set a breakpoint, and press F5.

If Onion is already there, the extension finds it: in `ONION_HOME/bin`, on the `PATH` or in the usual
install locations. **Onion: Install Onion** also updates it.

## Features

| | |
|---|---|
| Errors | as you type, for the whole project |
| Completion and hover | members by type, signatures, inferred types, doc comments |
| Navigation | definition, references, outline, symbols of the project |
| Changes | rename across the project, quick fixes for imports, misspelled names, null checks and missing cases |
| Inlay hints | inferred types, parameter names |
| Debugging | scripts, projects and tests: breakpoints, stepping, variables, expressions |

Highlighting, bracket matching and indentation work without Onion installed.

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
