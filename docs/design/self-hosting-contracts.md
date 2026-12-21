# Self-hosting: the contract passes

Typing's contract passes written in Onion, after the contract logic in
[self-hosting.md](self-hosting.md) ("Contracts: clause text, overrides and the prover").
Each keeps its Scala code as the stand-in, and `-Donion.standins=check` compares the two.

## History shapes, default order, proofs and framing

These passes are Onion code:
`src/main/onion-late/onion/compiler/typing/OnionContractPasses.on`.

| Part | What it decides |
|---|---|
| History shapes | whether a `history` clause is a preorder (E0108), and its plain relations |
| Default order | which default arguments are held back, and the order the rest are typed in |
| `ensures` proofs | each `ensures` against its body: proved, or W0028 with a counterexample |
| Override proofs | an override's body against the effective contract (W0025) |
| Framing | value-typed fields only in a clause (E0110), a Java superclass under a clause (E0111) |
| Purity | a contract clause with an effect (E0106), and the call it points at |
| Capabilities | a `tool`'s undeclared effect (E0077), unused capability (E0078), bad capability (E0079), and the operands `--plan` shows |

- `-Donion.contractpasses=scala` forces the Scala stand-ins.
- The Onion code reaches the compiler through `ContractPassHost` and `EffectPassHost`, small
  Scala classes. They hand over the Scala maps' iteration order, so reports come out in the same
  order, and run the effect inference, which purity and capabilities read.
- The `ensures` guard split (`EnsuresGuardSupport`) never refuses a method, so it has no logic
  to port.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |
| Same verdicts and the same order of defaults | `ContractPassesParitySpec`: 20,000 random history clauses, 5,000 random sets of default jobs |

## A write that breaks a `history`

The history-write pass is Onion code:
`src/main/onion-late/onion/compiler/typing/OnionHistoryWrites.on`.

- It finds the writes that break a `history` from the syntax alone (E0109), also in inherited
  methods and through `super` calls.
- It hands the rest to the solver: a proved history drops its runtime guard, a counterexample goes
  to the replay after code generation.
- What nothing settles is W0024, with its reason.
- `-Donion.historywrites=scala` forces the Scala stand-in, `HistoryWritePass`. The Onion code
  reaches the compiler through `HistoryWriteHost`, a small Scala class.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |
