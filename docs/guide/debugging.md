# Debugging

Start with what the error report says. Then print, and only then stop the program with a debugger.

## Read the report

A script names the line that failed and shows it. So does `onion run`, with the calls that led there:

```console
$ onion cart.on
cart.on:6: error: IllegalArgumentException: negative count: ink
  6 |     if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
  (run with --stacktrace for the full JVM trace)
```

| You ran | For the whole trace |
|---|---|
| `onion script.on` | `onion --stacktrace script.on` |
| `onion run` | `onion run --verbose` |
| `onion test` | the failing line is in the report; `--verbose` also shows what the tests printed |
| `java -jar app.jar` | it is always printed |

In a trace, look for your own files:

```text
	at cartMain.total(cart.on:6)
	at mainMain.main(main.on:3)
```

The functions of `cart.on` are in the class `cartMain`. The code of a lambda has a class of its own,
such as `cartMain$Closure1`.

## Print and log

- **`println(x)`** is quick. Records, lists and maps show their content.
- **`Log::debug("cache", ["size": n])`** may stay in the program. It prints only with
  `ONION_LOG=debug`.

## Ask for a type

When the compiler disagrees with you about a type, ask it. `:type` in the REPL does not run the code:

```text
$ onion repl
onion> val x = [1, 2]
onion> :type x.map { y -> y * 2.0 }
x.map { y -> y * 2.0 }: List[Double]
```

An editor with the [language server](../tools/language-server.md) shows it when you point at a name.

## Stop at a line

In VS Code with the [Onion extension](../tools/language-server.md#vscode-integration), click in the
margin beside the line and press F5. The program stops there and shows its variables.

Other editors that speak the Debug Adapter Protocol, such as Neovim or Emacs, can do the same.
[Set it up](../tools/language-server.md#debugging) with `onion-lsp --debug-adapter`.

### With jdb

Any JVM debugger can stop an Onion program and show its variables. Start the program so that it waits
for one:

```bash
export ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005"
onion run                 # or: onion script.on
```

Attach from another terminal. `jdb` comes with the JDK:

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at cartMain:7
main[1] run
Breakpoint hit: "thread=main", cartMain.total(), line=7 bci=83
main[1] locals
Method arguments:
items = instance of java.util.ArrayList(id=1237)
Local variables:
sum = 0
i = instance of Item(id=1238)
main[1] print i
 i = "Item(name=pen, price=120, count=2)"
main[1] where
  [1] cartMain.total (cart.on:7)
  [2] mainMain.main (main.on:3)
```

| Command | Does |
|---|---|
| `stop at cartMain:7`, `stop in Item.name` | sets a breakpoint, by line or by method |
| `locals`, `print i` | shows the variables, or one value |
| `next`, `step`, `cont` | goes to the next line, into a call, or on |
| `catch java.lang.IllegalArgumentException` | stops where it is thrown |

- For a jar, pass the same option to Java: `java -agentlib:jdwp=... -jar app.jar`.
- Run `unset ONION_JAVA_OPTS` when you are done. Otherwise, every `onion` command waits for a debugger.
- **Keep the address `127.0.0.1`.** Whoever can reach the port can run code as you.

## A program that hangs or is slow

The tools of the JDK work on a running Onion program:

```bash
jps -l                                   # the process id
jcmd <pid> Thread.print                  # what every thread is doing now
jcmd <pid> GC.class_histogram            # which objects fill the memory
```

`Thread.print` names your functions and lines, as a trace does. Take it twice, some seconds apart: a
line that is there both times is where the program waits.

To see where the time goes, record it with Flight Recorder and open the file in
[JDK Mission Control](https://jdk.java.net/jmc/):

```bash
ONION_JAVA_OPTS="-XX:StartFlightRecording=filename=run.jfr" onion report.on
jfr summary run.jfr
```

To time one part, use `Timing::measure("load") { load() }`.

## Only in production

- Log with fields, so that you can search: `Log::error("could not save", ["id": id], e)`.
- `server.accessLog()` gives every request an `id`. The line of an exception has the same one.
- [Running in Production](production.md) covers logs, metrics and health checks.

## The compiler is wrong

If it crashes, or a program does something else than its source says, that is a bug in Onion. Make the
program as short as you can and [report it](https://github.com/onion-lang/onion/issues/new?template=friction.md).

## Next Steps

- [Script Runner](../tools/script-runner.md) - Every option of `onion`
- [Error Codes](../reference/error-codes.md) - What a compile error means
