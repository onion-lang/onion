# Self-hosting: typing blocks and control flow

> **Historical.** The Scala classes, stand-ins and `-Donion.standins` switches named below are
> gone: the compiler is all Onion. The Onion files and the behaviour described are current. See
> [status and verification](self-hosting-endgame.md).

The typing of blocks and control-flow expressions, written in Onion after those in
[self-hosting-typing.md](self-hosting-typing.md). Each part is a late source under
`src/main/onion-late/onion/compiler/typing/`. Each keeps its Scala code as the stand-in, and
`-Donion.standins=check` compares the two.

## Blocks and `if`

| | |
|---|---|
| Onion source | `OnionControlExpressions.on` |
| Scala stand-in | `ControlExpressionTyping` (`standIn...` bodies) |
| Forces the stand-in | `-Donion.control=scala` |
| Scala side | `ControlExpressions` (interface) and `ControlHost` in `typing/ControlHost.scala` |

What the Onion code decides:

- A block's value is its last expression; only that one sees the expected type.
- An `if` narrows each branch by the facts of its condition, joins the branch types, adopts
  the expected type when both branches fit it, and pins an unpinned `Option::none()` / `[]`
  branch to the other branch's type (#3255).
- The checks `select` and `try` share: a boolean condition (E0000, E0070 for `Boolean?`), a
  branch that becomes a statement, a raw join checked against an applied target (#3241), and
  the join of several branches.

`ControlHost` keeps what is Scala-shaped: the narrowing facts (Scala maps), the flow-narrowing
guard, scopes opened with a by-name block, and the typed tree's statement constructors.

## Statements in a block

| | |
|---|---|
| Onion source | `OnionBlockElements.on` |
| Scala stand-in | `BlockElementLowering` (`standInTranslate` and its helpers) |
| Forces the stand-in | `-Donion.lowering=scala` |
| Scala side | `BlockElements` (interface) and `LoweringHost` in `typing/LoweringHost.scala` |

What the Onion code decides, for every statement form a block can hold:

- Local declarations: inferred, declared, `val` without an initializer, local `def`, and
  destructuring of a record, a `List` (by index) or a `Map.Entry`.
- Loops: `while` (an assignment in the condition narrows the loop body), `do`/`while`, `for`
  (with the induction variable), `foreach` over an array, an `Iterable`, or a map's
  `(k, v)` pairs, labeled loops, and `break`/`continue` outside a loop.
- `if` as a statement, including a guard clause that narrows the rest of the block.
- `return`, `throw`, `synchronized`, `select` as a statement, and `try` with resources and
  catch clauses (an unreachable catch is reported).
- A statement after one that cannot complete gets the unreachable-code warning.

`LoweringHost` keeps the same Scala-shaped parts as `ControlHost`, plus the typed tree's
statement and loop constructors.

## Call and pattern helpers

| Onion source | Scala stand-in | Forces the stand-in |
|---|---|---|
| `OnionCallableValues.on` | `CallableValueCallSupport` | `-Donion.callables=scala` |
| `OnionPatternEquals.on` | `PatternMatchSupport` | `-Donion.patternequals=scala` |
| `OnionMethodLookups.on` | `MethodLookupSupport` | `-Donion.methodlookups=scala` |

The interfaces and their hosts are in `typing/CallHelpersHost.scala`.

- `f(x)` on a local or field holding a function value is typed as `f.call(x)`. A null check
  narrows it (#3493). A still-nullable `f` gets E0070.
- `case 1, 2, 3:` in a value `select` becomes `x == 1 || x == 2 || x == 3`. A pattern that
  does not fit the scrutinee gets E0000.
- A method lookup reports E0005 (none), E0006 (two equally good) or E0013 (not accessible).
  Declaring a parameter twice in one scope reports E0007.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |
| Test suite in English and Japanese locales | `testFull` passes in both |
