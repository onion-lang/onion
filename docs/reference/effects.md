# Effects

Onion tracks what a call can do to the world outside the program. Every method has an
*effect set*, computed without running anything, and `--effects` prints it:

```bash
$ onion --effects report.on
Report#readCfg(java.lang.String): read
Report#main(java.lang.String[]): console,read
```

This page is the reference for the vocabulary, where the facts come from, and exactly
what the analysis does and does not promise. The capability layer built on top of it
(`tool` declarations, `requires`, `--plan`) is described in the
[tools guide](../guide/tools.md); this data layer shipped first, and the capability
layer now builds on it.

## The vocabulary

An effect names one way of touching the outside world. A call has a *set* of them; the
empty set prints as `pure`.

`read` is a filesystem read and `write` a filesystem write — an operation that does
both, such as `Files::copy`, carries both. `net` is network traffic in either
direction. `exec` covers starting, replacing or terminating a process, which is why
`System::exit` carries it as well as `Proc::run`. `env` is a read of the process
environment: environment variables, system properties, the working directory, JVM
statistics. `clock` covers both reading the clock and blocking on it, so `Timing::sleep`
and `DateTime::now` share it. `rand` is a draw from a random source, and `console` is
any use of the attached stdin, stdout or stderr.

The ninth member is different in kind: `unknown` means *the table cannot vouch for this
call*. An unlisted Java method is not known to be pure, and pretending otherwise would
make every guarantee built on this vocabulary a lie. `unknown` is therefore an effect
that propagates like any other, and the capability layer treats it as "needs an
explicit allow", never as "harmless".

One more effect is *internal*: `mutate` means *the call writes memory that outlives it* —
a field, an array element, a collection, a `StringBuilder`. It describes the program's own
state, not the outside world, so it is not a capability. A `tool` never declares it
(`requires { mutate }` is E0079), and the capability check never asks for it. It appears
in `--effects` and in the effect table, and it is what lets a contract expression say it
is pure: an expression that writes is not.

```
$ onionc --effects Counter.on
Counter#get(): pure
Counter#set(Int): mutate
Counter#<init>(Int): pure
```

A constructor that fills in its own `this` is not a mutation: nobody else holds the object
yet, so `new C(1)` stays `pure`. Writing to any other object is.

## Where the facts come from

Effects cannot ride on annotations in this compiler — Java methods reach the type
checker without theirs, nothing is emitted to bytecode, and the optimizer rebuilds
methods without them — so the facts live out of band, in a resource shipped with the
compiler (`onion/effect-table.txt`). Each line classifies one method, or a whole class
via a wildcard, and a specific entry beats its class's wildcard, which is how a
mostly-pure class declares its exceptions:

```
onion.DateTime#*=pure
onion.DateTime#now=clock
onion.Files#copy=read,write
onion.Cli#parse=console,exec
```

The table ships with the whole effectful surface of the standard library classified —
`Files`, `FileResource`, `Proc`, `Http`, `HttpResource`, `Config`, `IO`, `Cli`,
`DateTime`, `Timing`, `Rand`, `OnionMath`, `Archive`, `Db`, `Migration`, `Migrations`, `Schema`, `Seeds`, `Net`, `Server`, `WebApi`, `Sessions`, `RateLimit`, `Hash`, `Crypt`, `Retry`, `Cache`, `Future`,
`Concurrent`, `Log`, `ToolCli`, and `getOrPut` among the built-in extension methods
(`onion.prelude.Extension$Map_K_V`), which is `mutate` — plus the pure remainder of the stdlib (including the nested
values its entry points hand back, such as `Proc`'s result, `Http`'s response and
`Json::value`), a pure baseline for common JDK value and collection types and for
`java.time` (whose `now` methods are `clock`), JDK file I/O (`java.io` file
streams and `File`, `java.nio.file.Files`; stream wrappers such as `BufferedReader`
stay `unknown` because they may wrap `System.in` or a socket), and the JDK's well-known
effect points (`System::getenv`, `System::exit`, `Runtime::exec`, `Thread::sleep`,
`PrintStream` as the type of `System::out`).

Classes that hold changeable state — `List`, `Map`, `Set` and their implementations,
`StringBuilder`, `Iterator`, `Matcher`, `StringJoiner` — are listed the other way round:
the default is `mutate`, and only the methods known to leave the receiver alone are
`pure`. A method added in a later JDK is therefore a mutation until someone lists it, never
a false `pure`. Their constructors are `pure`.

Granularity is per-type, not per-instance. A `PrintStream` over a file would be a
`write`, but in Onion code a `PrintStream` is `System::out` or `System::err`, so the
type is classified `console`. When that distinction matters, the stdlib's own entry
points (`Files`, `IO`) are the precise path.

## Libraries can classify their own calls

A library jar does not have to leave its calls `unknown`. A jar on the **compile
classpath** — `-classpath`, the jars of a script's `//> using dep` directives, a
project's `[dependencies]` — may ship its own table at

```text
META-INF/onion/effect-table.txt
```

in the same format as the built-in one, and the compiler merges it in for that
compilation. A `tool` that calls the library then declares the real effects
(`requires { net, env }`) instead of `unknown`.

An effect in any table line may carry a **fixed operand**, `effect:operand`:

```text
# Class#method=effect[:operand][,effect[:operand]...]   or   Class#method=pure
onion.llm.Llm#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#text=pure
```

The operand is everything after the first `:` up to the next `,`, trimmed; it may not be
empty, and `pure` and `unknown` take none. A bare `net` still means "no operand", as
before. A fixed operand is shown by `--plan` and listed in `--contract`'s
`staticOperands` for every call of that method, exactly like an operand read off a
literal argument (see [Operands the source spells out](../guide/tools.md#operands-the-source-spells-out)); it
adds to those, it does not replace them. So a tool calling `Llm::ask(...)` plans as
`net api.anthropic.com` and `env ANTHROPIC_API_KEY`. The built-in table may use the
syntax too.

The rules a library table is held to:

- **Only its own classes.** A line counts only if the class's file
  (`a/b/C$D.class` for `a.b.C$D`) is in the same jar. Lines naming any other class are
  ignored, with one warning per jar, **W0018**, naming the jar, the line, and the classes.
- **The built-in table wins for `onion.*` and `java.*`.** For a class in either
  namespace, a built-in entry (specific or wildcard) beats the library's; a library may
  still classify an `onion.*` class the built-in table does not cover, such as
  `onion.llm.Llm`.
- **First on the classpath owns a class.** When two jars both classify a class, the one
  earlier on the classpath — the one the JVM loads the class from — is used, and the
  other's lines for that class are not consulted.
- **A malformed table is ignored whole.** A line that does not parse makes the entire
  table count for nothing (dropping a single line could leave a looser wildcard in
  charge of its method), reported as **W0017** with the jar and the line. Calls into the
  jar are then `unknown` again, so a tool fails with E0077 unless it admits `unknown`.

Library tables are read only when a program declares a `tool` (and for `--effects`),
and each jar's parsed table is cached by path, size and modification time, so the
resident daemon and the language server pay for a jar once. Directories on the
classpath are not consulted. Both warnings can be silenced with `--Wno W0017,W0018`.

## How a method's set is computed

For a method defined in your program, the compiler walks the typed body and takes the
union over every call in it: the table's verdict for external calls, and the callee's
own inferred set for calls to other methods in the program, joined transitively.
Recursion and mutual recursion converge by fixed point. Constructors participate the
same way — `new Loud()` carries whatever `Loud`'s constructor does, including its
superclass chain.

Two rules are deliberate over-approximations, chosen to be sound for boundary checking
rather than maximally precise. A closure's body is charged to the method that *creates*
the closure, not the one that eventually invokes it — invoking a function value is
`pure` in the table — because the creation site is the one the checker can always see.
And any call that neither the table nor the compiled sources can account for
contributes `unknown` rather than being dropped.

A default argument works the same way. Its effects are charged to each caller that
omits the argument, not to the method that declares it, so `--effects` has no line for
the default itself: with `def f(n: Long = System::currentTimeMillis())`, `f` is `pure`
and a caller of `f()` carries `clock`.

The result is an over-approximation in the other direction too: the analysis reports
what a body *can* do, not what it will do on a given run. A branch that never executes
still contributes its effects. That is the correct direction for the question the
vocabulary exists to answer — "what do I authorize when I run this?" — where missing an
effect would be a hole and listing an extra one is merely conservative.

## What this does not promise

Reflection, `ClassLoader` tricks and native code are outside the model; they surface as
`unknown` at the call that reaches them, not as clairvoyance about what they do. The
table classifies the stdlib as shipped — a user-supplied class named `onion.Files` is
not consulted against its source. And an effect set is not a security sandbox: nothing
stops a program from running; the set is the honest input to the layers that decide
whether it *should*.

The same walk also records, for `--plan`, the operands it can read off the source — a
literal URL's host, a `Proc` command with its literal arguments, a
`System::getenv` variable name, a literal path (see [Operands the source spells out](../guide/tools.md#operands-the-source-spells-out)).
Those are a lower bound in the opposite sense from the effect set: every operand listed
is one the program can reach, but an operand that is not a literal is reported as
`(operand not statically known)`, never guessed.
