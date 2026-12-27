# Effects

An effect is something a call can do to the world outside the program, such as reading a
file or using the network. The compiler works out the effects of every method, and
`--effects` prints them:

```bash
$ onionc --effects Report.on
Report#main(java.lang.String[]): console,read
Report#readCfg(java.lang.String): read
Report#<init>(): pure
```

`onionc --effects` compiles and prints. `onion --effects` prints, and then runs the script.

This page lists the effects, says where they come from, and says what the analysis does and
does not promise. A `tool` uses them to declare what it may do: see the
[tools guide](../guide/tools.md).

## The vocabulary

A method has a set of effects. The empty set prints as `pure`.

| Effect | What the call can do |
|---|---|
| `read` | Read the file system |
| `write` | Write the file system. `Files::copy` has both `read` and `write` |
| `net` | Use the network, in either direction |
| `exec` | Start, replace or end a process: `Proc::run`, and `System::exit` too |
| `env` | Read the process environment: environment variables, system properties, the working directory, JVM statistics |
| `clock` | Read the clock or wait on it: `DateTime::now`, `Timing::sleep` |
| `rand` | Draw from a random source |
| `console` | Use stdin, stdout or stderr |
| `unknown` | Anything: the compiler has no facts about this call |

A Java method that nobody has classified is `unknown`, not `pure`. A `tool` that makes such a
call must allow `unknown` explicitly.

One more effect, `mutate`, is internal. It means that the call writes memory that outlives it:
a field, an array element, a collection, a `StringBuilder`. It is about the program's own
state, so a `tool` never declares it (`requires { mutate }` is E0079). A
[contract](specification.md) expression must be free of it.

```
$ onionc --effects Counter.on
Counter#set(int): mutate
Counter#get(): pure
Counter#<init>(int): pure
```

A constructor that fills in its own `this` does not mutate anything, because nobody else
holds the object yet. So `new Counter(1)` is `pure`.

## Where the facts come from

The compiler ships with a table, `onion/effect-table.txt`. Each line classifies one method,
or a whole class with `*`. A line for one method beats the line for its class:

```
onion.DateTime#*=pure
onion.DateTime#now=clock
onion.Files#copy=read,write
onion.Cli#parse=console,exec
```

The table covers:

- **The standard library, all of it.** The classes with effects are `Files`, `FileWatcher`, `FileResource`, `Csv`,
  `Proc`, `Http`, `HttpResource`, `Config`, `IO`, `Terminal`, `Cli`, `DateTime`, `Timing`, `Bench`, `Rand`,
  `OnionMath`, `Archive`, `Db`, `Migration`, `Migrations`, `Schema`, `Seeds`, `Net`, `Server`,
  `WebApi`, `Sessions`, `RateLimit`, `Hash`, `Crypt`, `Jwt`, `Retry`, `Cache`, `Future`, `Concurrent`,
  `Cron`, `Mail`, `Log` and `ToolCli`. Among the built-in extension methods, `getOrPut` on a `Map`
  (`onion.prelude.Extension$Map_K_V`) is `mutate`.
- **Common JDK values and collections**, and `java.time`, whose `now` methods are `clock`.
- **JDK file access**: the file streams and `File` in `java.io`, and `java.nio.file.Files`.
  Wrappers such as `BufferedReader` stay `unknown`, because they may wrap a socket or `System.in`.
- **Well-known JDK calls with effects**: `System::getenv`, `System::exit`, `Runtime::exec`,
  `Thread::sleep`, and `PrintStream`, the type of `System::out`.

For classes that hold changeable state, such as `List`, `Map`, `Set`, `StringBuilder`,
`Iterator`, `Matcher` and `StringJoiner`, the default is `mutate`. Only the methods known to
leave the object alone are listed as `pure`, and so are the constructors. A method that a
later JDK adds is therefore never `pure` by mistake.

The table knows types, not objects. A `PrintStream` counts as `console` even when it writes
to a file. When that matters, use `Files` and `IO`.

## Libraries can classify their own calls

A library's jar may carry its own table, in the same format, at:

```text
META-INF/onion/effect-table.txt
```

The compiler reads it from every jar on the compile classpath: `-classpath`, a script's
`//> using dep` lines, and a project's `[dependencies]`. A `tool` that calls the library then
declares the real effects, such as `requires { net, env }`, instead of `unknown`.

An effect may name a fixed operand, `effect:operand`:

```text
# Class#method=effect[:operand][,effect[:operand]...]   or   Class#method=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#claude=pure
```

- The operand is everything from the first `:` to the next `,`, without the spaces around it.
- It may not be empty, and `pure` and `unknown` take none.
- `--plan` shows it, and `--contract` lists it in `staticOperands`, for every call of that
  method. It adds to the operands read from the call itself (see
  [Operands the source spells out](../guide/tools.md#operands-the-source-spells-out)).

The compiler holds a library's table to these rules:

- **Only its own classes.** A line counts only if the class's file is in the same jar. Other
  lines are ignored, with one warning per jar, **W0018**.
- **The built-in table wins for `onion.*` and `java.*`.** A library may still classify an
  `onion.*` class that the built-in table does not cover, such as `onion.llm.Llm`.
- **The first jar on the classpath owns a class.** When two jars classify the same class, only
  the lines of the first one count.
- **A malformed table is ignored whole.** Warning **W0017** names the jar and the line. Calls
  into the jar are `unknown` again, so a `tool` that uses it fails with E0077.

The compiler reads these tables only for a program that declares a `tool`, or with
`--effects`. It does not look in directories on the classpath. `--Wno W0017,W0018` silences
both warnings.

## How a method's set is computed

The compiler looks at every call in the body and joins their effects:

- A call to a library takes its effects from the table.
- A call to a method or constructor of your program takes the effects computed for that one,
  through any number of calls, recursion included.
- A call that neither accounts for is `unknown`.

Two cases may surprise you:

- **A lambda** counts for the method that creates it, not for the one that calls it.
- **A default argument** counts for each caller that omits it. With
  `def f(n: Long = System::currentTimeMillis())`, `f` is `pure` and a caller of `f()` has `clock`.

The result says what a method *can* do, not what it will do in one run. A branch that never
runs still counts. The question is "what do I allow when I run this?", so an extra effect is
harmless and a missing one is not.

## What this does not promise

- **It is not a sandbox.** Nothing stops a program from running. The effects are there so that
  you, or a `tool`, can decide whether it should.
- **Reflection, class loaders and native code are not followed.** The call that reaches them is
  `unknown`.
- **The table describes the standard library as shipped.** If you supply your own class named
  `onion.Files`, the table still answers for it.
- **Operands are incomplete.** `--plan` also shows operands it can read in the source: the host
  of a literal URL, a `Proc` command, the name given to `System::getenv`, a literal path. An
  operand that is not a literal prints as `(operand not statically known)`, and is never guessed.
