# Self-hosting the JVM backend

The JVM backend lives in `src/main/onion-late/onion/compiler/backend/`. The pipeline calls
`BytecodeGenerationPhase.on` directly. The phase passes the typed classes to
`asm/OnionCodeGeneration.on`, then returns the generated classes in declaration order.

## Parallel generation

`OnionClassGeneration.on` schedules the classes and keeps a separate book for each host.
The book numbers closures from one and collects accessors for protected fields and methods
of foreign-package superclasses (#2910, #3218). The scheduler returns the primary classes
first, then the closures in host order. Set `-Donion.codegen.sequential=true` to use a single
thread.

`OnionCodeGeneration.on` saves the current class and method visitor while emitting a nested
closure. Resuming with the same visitor preserves open loops (#2913). `MethodScans.on`
memoizes try-block and capture scans per worker. It forgets the class's tree when generation
finishes, including on failure.

## Method state

- `OnionCodeVisitor.on` dispatches terms and statements to concrete Onion emitters.
- `MethodEmitter.on` installs the tracking visitor, records source lines and writes debug
  entries for slots already remapped by ASM.
- `OnionLocalSlots.on` maps typed local indexes to JVM slots and tracks captures and boxes.
- `OnionStackTracking.on` records the operand stack. A jump out of an expression drops
  operands above the loop's starting depth and runs the pending finally blocks (#2932).
- The seed builds `AsmUtil.on` and `generics/Erasure.on` together. Typing and emission
  use the same erased types and JVM descriptors, including nullable primitive boxes.

## Separate compilation

`OnionGenericSignatures.on` writes JVM generic signatures and the extra type information
needed for Onion. `MemberMetadata.on` stores this information as a UTF-8 `OnionSignature`
attribute, including nested nullable types. It also records dictionary parameters.

`OnionSignatureReader.on` resolves names against a member's environment. It accepts the
types only if they erase to the member's descriptor. An unknown version, malformed text
or a missing type falls back to the ordinary JVM signature and descriptor. The
`OnionSignature.parse` grammar model lives in test sources so that
`SeparateCompilationNullabilitySpec` can check the format independently.

## Checks

`BackendBookkeepingSpec` checks 400 random instruction streams, 300 slot-allocation traces
and per-class closure numbering. `BootstrapFixpointSpec` recompiles both Onion source trees
and compares every generated class file byte for byte.
