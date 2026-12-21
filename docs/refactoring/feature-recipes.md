# Compiler feature recipes

These recipes describe the extension seams the maintainability program intends
to preserve. Suites are the `*_test.on` files in `src/test/onion/tests/`;
[Building from Source](../contributing/building.md#one-suite) shows how to run one.
"Both locale suites" means `./build.on test --language en`, then `--language ja`.

## Add a friendly parser hint

1. Identify the owning family. Unsupported `switch` / `when` / `match` /
   `default` / `elif` / `unless` / `until` / `except` forms belong to
   `ControlFlowSyntaxHints`; other rules remain in `SyntaxHintClassifier` until
   a cohesive family boundary is justified. Both sets of rules are Onion source:
   `ControlFlowHintRules.on` and `SyntaxHintRules.on` under
   `src/main/onion/onion/compiler/parser/`.
2. Add a failing literal case to the owning direct suite. Add a
   `SyntaxHintClassifier_test.on` case when the rule can collide across families.
3. State which broader rule or family the new case must precede.
4. Add the message key to both `errorMessage.properties` bundles.
5. Add or update one end-to-end `*Hint_test.on` for the real malformed source.
6. Add an i18n test when the hint has new text or arguments.
7. Implement the smallest pattern and ordered branch in the owning family.
8. Mutate its key or priority locally and confirm the focused test fails.
9. Run focused tests and both locale suites.

Change `OnionFastParser.on` only when accepted syntax changes; a hint for rejected
foreign syntax usually needs no parser change.

## Change accepted syntax

1. Add parser tests for success, rejection boundaries, locations, and recovery.
2. Edit `src/main/onion-late/onion/compiler/parser/OnionFastParser.on`.
3. Update `docs/grammar.txt`.
4. Add rewriting or typing tests before downstream changes.
5. Run parser, recovery, samples, English, and Japanese suites.

## Add a rewriting transformation

1. Write the accepted input AST and promised output invariant.
2. Add a characterization test with hand-built or parsed input and literal
   expected AST behavior.
3. Add ordering tests for adjacent transformations.
4. Implement a named pass with no parser, typing, or tool dependency.
5. Wire it into `OnionRewriting` without changing other pass order.
6. Mutate or remove the transformation and confirm the test fails.
7. Run rewriting, typing, codegen, sample, and full locale suites.

## Add a typing rule

1. Identify the owning pass: header, outline, body, or duplication.
2. Add a focused compile-success or exact-diagnostic test first.
3. Reuse the narrowest helper capability; do not add a general accessor to
   `Typing` unless multiple consumers require the same coherent capability.
4. Cover generic, nullable, primitive/boxed, and error-cascade boundaries when
   relevant.
5. Run the focused suite, `PipelineRunner_test.on`, codegen execution tests, and
   both full locale suites.

## Add a diagnostic

1. Decide whether it is parse, semantic, warning, or internal.
2. Preserve source file, line, column, span, code, and locale as separate
   contract dimensions.
3. Add message resources in English and Japanese together.
4. Test rendering through `DiagnosticRenderer` when caret or span behavior is
   involved.
5. Ensure a failed speculative typing path does not leak duplicate diagnostics.

## Add a compiler phase

1. Define a narrow `CompilerPhase[In, Out]` adapter.
2. Add a `PipelineRunner_test.on` case for order, timing, short-circuiting, and
   diagnostic behavior.
3. Extend `CompilationPhases` and `defaultPhases` in one commit.
4. Decide which debug artifact, if any, belongs in `PhaseContext`.
5. Update compile-profile and architecture docs.
6. Run the full compiler and tool suites.

## Change ASM code generation

1. Keep pipeline code dependent on `BytecodeGenerationPhase`, never on the emitters in
   `backend/asm/`.
2. Add a source-level program that exercises the bytecode behavior.
3. Assert runtime output or JVM verification, not only byte-array existence.
4. Cover bridge, closure capture, stack control flow, and debug metadata when
   the change touches them.
5. Run `CodegenCorrectness_test.on`, relevant focused suites, samples, and both
   locale full suites.

## Change ADT enum expansion

1. Change `rewrite.AdtEnumLowering` for generated interface/case declarations.
   Do not give it the `OnionRewriting` instance or its mutable scopes.
2. Keep ADT selection and generated-body traversal in `OnionRewriting.rewrite`.
   Homogeneous enums must continue down their separate path.
3. Extend `AdtEnumRewriting_test.on` with a complete expected AST, including
   generic arguments, declaration order and source positions.
4. Run the enum execution suites and `RewritingErrorLocation_test.on`, then both
   full locale suites. For a pure move, compare emitted `run/AdtExpr.on` classes
   before and after without regenerating expected outputs from the new code.

## Before committing any compiler refactor

- Focused RED was observed for the intended missing behavior or seam.
- Focused GREEN and mutation sensitivity were observed.
- Public behavior and diagnostics remain unchanged unless explicitly scoped.
- `./build.on test-scripts` passes.
- `git diff --check` passes.
- No generated or machine-local files are tracked.
- The decision log and current architecture are updated when a boundary changes.
