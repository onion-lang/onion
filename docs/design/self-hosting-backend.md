# Self-hosting: the code generator's bookkeeping

Every instruction the compiler writes is Onion code (see [self-hosting.md](self-hosting.md)).
This page lists the code generator's other parts written in Onion: the ones that keep track
of a method while it is written, and the reader of the compiler's own class-file attribute.
Their Scala stand-ins are deleted, with the `-Donion.<part>=scala` switches the sections
below name. A missing Onion part is an internal error.

## Reading the `OnionSignature` attribute

A class compiled by Onion records `T?` types in an `OnionSignature` attribute. Reading it
back is Onion code: `src/main/onion-late/onion/compiler/backend/asm/OnionSignatureReader.on`.
It parses the text, resolves its names in the order the Scala reader did, and gives the
member's types only when they erase to its descriptor.

- The Scala stand-in has been removed. `OnionSignature.parse` stays in Scala as the grammar's reference, which the specs check.
- The resolver it is given is `SignatureResolver` (`OnionSignature.Resolver` stays as its name in Scala).

## Following the operand stack

A `break` inside an operand (`10 + (if c { continue } else { i })`) must drop what is on the
stack first (#2932). The tracker that knows the stack, and the visitor that feeds it every
instruction, are Onion code: `src/main/onion-late/onion/compiler/backend/asm/OnionStackTracking.on`.

- `-Donion.stacktracking=scala` forces the Scala stand-in, `OperandStackTracker`.
- Code generation asks it through `StackTracking` (`depth`, `popsDownTo`).

## The slots of a method's locals

Which JVM slot each local lives in, which locals are parameters or boxes shared with a
closure, and the LocalVariableTable rows, are kept by Onion code:
`src/main/onion-late/onion/compiler/backend/asm/OnionLocalSlots.on`.

- `-Donion.localslots=scala` forces the Scala stand-in, `StandInLocalVarContext`.
- Code generation makes a table through `LocalSlots` (`fresh`, `closure`).

## Closures, accessors and the order of classes

While a class is generated, code generation writes down its closure classes (numbered per
class, `Host$Closure1`, ...) and the accessors its closures need for protected members of a
foreign-package superclass (#2910, #3218). The classes of a compilation are generated in
parallel and handed back in declaration order. Both are Onion code:
`src/main/onion-late/onion/compiler/backend/asm/OnionClassGeneration.on`.

- `-Donion.classbooks=scala` forces the Scala stand-ins, `StandInClassBook` and `StandInClassScheduler`.

## Handing each node to its emitter

The visitor that walks a method's terms and statements, hands each to the emitter for its
kind and writes line-number entries, is Onion code:
`src/main/onion-late/onion/compiler/backend/asm/OnionCodeVisitor.on`.

- `-Donion.visitor=scala` forces the Scala stand-in, `AsmCodeGenerationVisitor`.
- It is used only when every emitter it hands nodes to is the Onion one.

## The generator itself

What wires the emitters together is Onion code too:
`src/main/onion-late/onion/compiler/backend/asm/OnionCodeGeneration.on`. It keeps the state
of the class being generated (per thread, since classes are generated in parallel), reuses
the visitor of the method being written, and answers what the emitters ask: modifiers,
boxing on the stack, whether a body ends in `return`, the nested types of a class.

- `AsmCodeGeneration` stays in Scala as a thin class that loads it, with the static type
  helpers (`asmType`, `boxAsmType`) that Scala code still calls.
- `ClosureCodegen` and `BridgeMethodEmitter` are gone: the generator makes the Onion
  emitters directly.

| Check | Result |
|---|---|
| Same answers as the stand-in on malformed and well-formed attribute text, and on 400 random instruction streams, and on 300 random slot requests | `BackendBookkeepingParitySpec` |
| Same class files, errors and warnings as the stand-ins | the whole suite with `-Donion.standins=check`: no difference |
