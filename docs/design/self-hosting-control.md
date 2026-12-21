# Self-hosting: typing blocks and control flow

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

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |
| Test suite in English and Japanese locales | `testFull` passes in both |
