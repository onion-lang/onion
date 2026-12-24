# Language Server (`onion-lsp`)

The Onion Language Server provides IDE features for `.on` files. It is used
by the VSCode extension (`vscode-onion/`) and can be integrated with any
editor that supports the Language Server Protocol.

## Starting the server

```bash
onion-lsp
```

The server communicates over stdin/stdout using LSP.

## Supported features

| Feature | Description |
|---------|-------------|
| Diagnostics | Compilation errors and warnings as you type, for the whole project |
| Hover | The declaration, inferred type and doc comment of a name; documentation for keywords and built-in types |
| Go to definition | Jump to what a name refers to, in any file of the project |
| Find references | Every use of a name in the project, tests included |
| Highlights | The other uses, in the file, of the name at the cursor |
| Code completion | Members after `.`, `?.` and `::`; keywords, built-ins, modules, and user-defined symbols elsewhere |
| Document symbols | Outline view of classes, interfaces, methods, enums, records, and fields |
| Workspace symbols | Search symbols across the open documents and their projects |
| Signature help | Method signatures while typing a call |
| Rename symbol | Rename what the cursor is on, in every file of the project |
| Quick fixes | Corrections for an error, such as adding an import |
| Inlay hints | Inferred types and parameter names, shown in the text |
| Formatting | Normalises spacing, sharing its implementation with `onion fmt` |
| Semantic tokens | Colours each identifier by what the document declares it to be |

### Project diagnostics

A file with an `onion.toml` above it is checked together with every file under `src/`, as
`onion build` compiles them. Nothing has to be saved or built first.

- A document open in the editor counts with its unsaved text, new files included.
- When you rename a method in one file, the files that still use the old name show the error.
  That includes files you have not opened.
- Closed files show errors only. Open files show warnings too.
- While a file does not parse, it shows its syntax errors. The other files keep using its last
  version that parsed.
- A file under `tests/` is checked against `src/` while it is open.

The check runs in the background, so typing is never held up.

### Member completion

After `.`, `?.` or `::` the list holds the members of what stands before it, and nothing else.

| You type | You get |
|---|---|
| `s.` with a `String` | its methods, the extension methods for `String` |
| `xs.map { x -> x.` | the members of the element type |
| `this.` | private members too |
| `IO::`, `Color::` | static methods, static fields, enum constants |

- Types come from the compiler, so inference and null checks count.
- Each entry shows its parameters and its type: `map((Int) -> U): List[U]`.
- An overloaded method is listed once, with the number of other overloads.
- The line may be unfinished, and so may the blocks around it.
- When the type is unknown, the list falls back to the methods and fields the open documents declare.

### Definition and hover

Both ask the compiler what a name refers to, instead of looking for the same word.

- `a.run()` leads to the `run` of `a`'s class, and to the overload the arguments pick.
- A local variable, a parameter or a type parameter leads to its own scope's declaration.
- In a project, the definition may be in a file you have not opened.
- A library name has no definition to jump to. Hover shows its signature.
- Hover on a variable declared without a type shows the type the compiler inferred.
- Hover shows the `/** … */` comment above a class, method or field.

In code the compiler cannot resolve yet, both fall back to declarations of the same name.

### References

Find references lists the places that name the same thing, not the same word.

- It searches `src/` and `tests/`, open or not. For a script it searches the script.
- An interface's method, the methods that implement it and their overrides count as one.
- Comments and strings are left out; the code in a `#{ … }` interpolation counts.

### Rename

Rename changes a name everywhere it refers to the same thing, in every file of the project,
tests included.

- Another variable, field or method of the same name keeps its name.
- An interface's method is renamed with its implementations and overrides.
- Comments and strings stay as they are. The code in a `#{ … }` interpolation is renamed.
- A reserved word is written in backticks: `` `class` ``.

**The result is compiled before you see it.** Every name must still mean what it did.
Otherwise the rename is refused, and the message says why:

| Refused when | Example |
|---|---|
| the new name clashes, or would be captured | renaming `a` to `b` where `b` is a parameter |
| a library declares the name, or a method it overrides | `toString` |
| a file does not parse | fix the syntax error first |
| code with errors uses the name in an unknown way | fix the error first |

Rename does not see names outside the code. Check these yourself: a JSON or YAML key that
`derive!` takes from a record component, and a command-line flag taken from a parameter.

### Quick fixes

Put the cursor on an error and open the light bulb (`Ctrl+.` in VS Code).

| Error | Fix |
|---|---|
| a misspelled name | change it to the similar name the message gives |
| E0003, an unknown type | import it, from the project, its dependencies, the standard library or the JDK |
| `readText(p)`, not imported by default | write `Files::readText(p)` |
| E0070, a value that may be null | `?.`, `?[` or `!!` |
| E0042, a `match` that misses cases | add the cases |
| E0067, a last expression that is not returned | add `return` |
| E0037, abstract methods not implemented | write them, with their types and imports |

- An import goes into the file's `import { … }` in alphabetical order, or starts one.
- A class has one import fix for each package that has that name. Everyday packages come first.
- Added cases and methods throw `UnsupportedOperationException` until you write them.

### Inlay hints

The editor shows what the code leaves out. The grey text is not part of the file.

| You write | You see |
|---|---|
| `val ys = xs.map { x -> x.length() }` | `val ys: List[Int] = xs.map { x: String -> x.length() }` |
| `foreach (k, v) in m { … }` | `foreach (k: String, v: Int) in m { … }` |
| `connect("db", 3, true)` | `connect(host: "db", retries: 3, verbose: true)` |

- A type that the line already shows gets no hint: `val n = 1`, `val b = new StringBuilder()`.
- Only literal arguments get a parameter name. A name of one letter is left out.
- So is the name of an only parameter, unless the literal is `true`, `false` or `null`.
- A number from a map or a Java method shows as `Int`, though it may be null.

To turn them off in VS Code, set `"editor.inlayHints.enabled": "off"`.

### Semantic tokens

An editor's own colouring goes by the look of a word, so `Greeter`, `greet` and `count` look alike.
The server colours each name by what the document declares it to be: a class, interface, enum,
record, method, field or local variable.

- **A name it is unsure of keeps the editor's colour.** That includes a word that is a keyword only
  in some places, such as `conforms`.
- **Your theme must support it.** In VS Code, `"editor.semanticHighlighting.enabled": true` turns it
  on for any theme.

### Formatting

The editor formats a file exactly as `onion fmt` does, so an editor and a CI check always agree.

- It tightens punctuation. It does not reindent, move a line break or touch tabs.
  [Why](project-cli.md#onion-fmt)
- Before it changes the file, it checks that the new text has the same tokens as the old. If not,
  the file stays as it is.

### Classpath and script dependencies (`//> using`)

A file with an `onion.toml` above it is validated as `onion build` compiles it: with the
other sources of the project and the dependencies `onion.toml` declares. A file without one is
a standalone script, validated against `.` plus the jars its
[`//> using dep` directives](script-runner.md) resolve to — the same
parser, resolver and cache as `onion script.on` and `onionc`, so the editor sees the
classpath a run sees.

- **A download never blocks the editor.** Until the libraries have arrived, a note on the directive
  lines says so, and the errors of the script are held back. Then the file is checked again.
- **A malformed directive** is an error at its line and column, with the message
  `onion` and `onionc` print. The rest of the file is still validated, against the jars
  the script last resolved.
- **A dependency that cannot be resolved** is an error on the directive lines with the
  resolver's message, and the file is validated without it. The failure is remembered
  rather than retried on every keystroke; saving the file retries it.
- **Inside a project, directives are not used**, as `onion build` does not use them; a
  warning on the directive lines says to declare the dependency in `onion.toml`.
  (`onion file.on` and `onionc file.on` still read them when given the file directly.)

## Debugging

`onion-lsp --debug-adapter` is a debugger for editors. It speaks the
[Debug Adapter Protocol](https://microsoft.github.io/debug-adapter-protocol/) over stdin/stdout.
It needs a JDK; a Java runtime without the `jdk.jdi` module is not enough.

| You can | Notes |
|---------|-------|
| Stop at a line | also only when a condition holds (`count > 10`), or to write a message (`count is {count}`) without stopping |
| Stop at an exception | an uncaught one by default; caught ones too if you ask |
| Step | over, into and out. The standard library and Java's classes are passed through, but a lambda they call is not |
| Look at variables | records, lists and maps show their content. A lambda also shows the variables it shares with the method around it |
| Evaluate an expression | in the watch list, on hover or in the console: fields, method calls, operators, indexes, `new`. Not lambdas |

A `launch` configuration takes these keys:

| Key | Value |
|-----|-------|
| `program` | the script to run |
| `command` | `"run"` or `"test"` in place of `program`: runs the project, or its tests |
| `args` | arguments, as a list |
| `cwd` | the directory to run in; the script's own by default |
| `env` | environment variables |
| `classpath` | extra classpath entries for a script, as a list |
| `vmArgs` | options for Java, as a list |
| `console` | `"internalConsole"` shows the output in the debugger. By default, an editor that can opens a terminal, where the program can also read input |

An `attach` configuration takes `host` (`127.0.0.1`), `port` (`5005`) and `cwd`, the project's
directory. Start the program so that it
[waits for a debugger](../guide/debugging.md#with-jdb). It goes on when you detach.

For example, in Neovim with [nvim-dap](https://github.com/mfussenegger/nvim-dap):

```text
local dap = require("dap")
dap.adapters.onion = { type = "executable", command = "onion-lsp", args = { "--debug-adapter" } }
dap.configurations.onion = {
  { type = "onion", request = "launch", name = "Script", program = "${file}" },
  { type = "onion", request = "launch", name = "Tests", command = "test", cwd = "${workspaceFolder}" },
}
```

## Symbol support

The language server indexes the following symbols from open documents:

- Classes, interfaces, enums, and records
- Methods (`def`)
- Class-level fields (`val` / `var`)
- Method arguments and local variables

They are used for completion, document symbols and workspace symbols. Workspace symbols also
cover the classes, methods and fields in the other files of an open document's project.

## VSCode integration

Install the [Onion Language extension](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang).
It starts `onion-lsp` when you open an `.on` file, and debugs the file when you press F5: a project's `src/` as `onion run`, its `tests/` as `onion test`, and any
other file as a script.
[Installation](../getting-started/installation.md#visual-studio-code) says how to get it.
