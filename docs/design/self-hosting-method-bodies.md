# Self-hosting: typing method and constructor bodies

How the compiler sets up and checks a method's or constructor's body, written in Onion. The
Scala code (`MethodBodySupport`) stays as the stand-in, and `-Donion.standins=check` compares
the two (see [self-hosting-bootstrap.md](self-hosting-bootstrap.md), "Late sources").

| Part | Onion source (`src/main/onion-late/onion/compiler/typing/`) | Forced by |
|---|---|---|
| Default arguments | `OnionParameterDefaults.on` | `-Donion.parameterdefaults=scala` |
| Constructor delegation | `OnionConstructorBodies.on` | `-Donion.constructorbodies=scala` |
| Body setup | `OnionMethodBodies.on` | `-Donion.methodbodies=scala` |
| Contract clauses | `OnionContractClauses.on` | `-Donion.contractclauses=scala` |

## Default arguments

A default becomes a synthetic method of the callee's class:

```onion
def f(a: Int, b: Int = a + 1)   // b's default: f$default$2$C(a: Int): Int
```

- It is typed as the method's body would see it, with only the earlier parameters bound
  (#2358, #2375). It is checked like `val b: Int = e` (#2541).
- The class's name is part of the method's name, so a subclass never overrides it (#2548).
- Two overloads over the same erased types get `$2`, `$3`, ... (#3168).
- Defaults are typed before any body, so a call written above the method sees them (#2637).
  Extension methods and constructors work the same way (#2653).
- A method with no defaults still names its parameters, for a named call above it (#3105, #3248).

## Constructor delegation

A constructor's `: Super(args)` or `: this(args)` picks the constructor it calls:

- Arguments are typed in the order written, also with names (#2659, #2660).
- A missing trailing argument takes its default; a vararg tail is packed (#2801).
- An `Int` boxes into an `Integer` slot, and a type variable slot of a generic superclass is
  fitted from the arguments (#3006).
- `this` before the delegation is E0090. An inaccessible super constructor is E0013.
- `null` passed to a non-null parameter warns with W0012.

## Body setup

Every method, constructor and extension method body is typed in a context built the same way:

- Each parameter is bound. One the body never assigns narrows like a `val` (#273).
- A parameter that a closure captures while the body assigns it lives in a box (#2335).
- Defaults typed ahead of the bodies are reused, so their parameters count as used.
- An extension method binds its receiver as an immutable `this`.

After the body:

- A value-returning body that can end without `return` is an error. It names the last line
  when that line's value fits the return type (#3605).
- Under `--contracts runtime`, a constructor checks the class's `invariant` after its body.
  A body with its own `return` is not checked and warns W0026 instead.

## Contract clauses

`requires`, `ensures`, `invariant` and `history` (RFC #2557) are typed as conditions:

- A clause that is not a condition gets the clause hint (#2605). With `--contracts off`
  each clause is E0105.
- `result` exists only in `ensures`; `old(e)` only in `ensures` and `history`.
- A `history` that is not a preorder is reported.

Under `--contracts runtime`:

- A `requires` becomes a guard at the top of the body. Its message shows the parameters the
  clause names (#3613).
- With an `ensures`, or a class `invariant`/`history`, the body moves to a private
  `m$body` and `m` becomes the guard.
- A superclass's or an interface's `history` guards the subclass too, when it reads the
  same fields there (#2731, #2735).
- A clause the guard cannot enforce warns W0026.

The Onion code reaches the typing through `MethodBodyHost`.
