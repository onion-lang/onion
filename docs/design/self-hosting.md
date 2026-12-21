# Self-hosting — plan and findings

Status: **in progress.** Steps 1 and 3 are done. Step 2 continues. Step 4 has its first part: the scanner.

The goal is to write more of Onion in Onion: first the standard library, then the
compiler itself.

## Where we are

| Part | Written in | Size |
|---|---|---|
| Compiler | Scala | about 72,000 lines |
| Standard library | Java | about 14,400 lines |
| Standard library | Onion | `Format`, `Stats`, `Hash`, `Text`, `Assert`, `OnionMath`, `Codec`, `Scalars`, `Strings`, `Rand`, `Timing`, `Resources`, `Csv`, `Regex`, `Archive`, `HttpResource`, `ContractViolation`, `Residue`, the prelude, `Fraction`, `Vec2` |
| Compiler | Onion | the rewriting phase (`OnionRewriting.on`, about 2,700 lines); the optimizations: tail calls (`OnionTailCallOptimization.on`, about 600 lines) and mutual recursion (`OnionMutualRecursionOptimization.on` and `TailCallGraph.on`, about 1,000 lines); the parser (`OnionFastParser.on`, about 3,950 lines); the scanner (`OnionScanner.on`, about 900 lines); the syntax-error hints (`SyntaxHintRules.on` and `ControlFlowHintRules.on`, about 1,350 lines); the SAT solver and its proof checker behind contract checking (`SatSolver.on`, about 430 lines); the sample values a `law` is checked against (`SampleValues.on`, about 200 lines); `Modifier`, `StaticImportItem`, `StaticImportList`; in `toolbox`: `Inputs`, `Paths`, `Systems`, `SymbolGenerator`, and `Similarity` (the search behind "did you mean") |

The build already has the hook this needs: it compiles `src/main/onion` with the compiler
it has just built and ships the class files in `onion.jar`.

## Plan

1. **Pilot port and gap list.** Rewrite two small pure classes in Onion, with the same
   public API and the same tests. Record what could not be written. *(Done: this page.)*
2. **Port the standard library in stages.** Pure classes first (`Hash`, `Text`, `Assert` and
   `OnionMath` are done; then `Scalars`, `Strings`, `Colls`), then the ones that wrap I/O.
   Fix the compiler gaps the ports find. *(In progress: see step 2 findings.)*
3. **Design the bootstrap (RFC).** A compiler part written in Onion needs an earlier
   compiler to build it. Decide the stages: a released `onion.jar` as stage 0, and a check
   that stage 1 and stage 2 produce the same output. *(Decided:
   [self-hosting-bootstrap.md](self-hosting-bootstrap.md).)*
4. **Write the first compiler part in Onion.** The lexer is the first candidate: it has
   few dependencies, and a differential test can compare its tokens with the Scala lexer's.
   *(Done for the scanner: see step 4 findings.)*

## Step 1 findings

`onion.Format` and `onion.Stats` are now `src/main/onion/onion/Format.on` and `Stats.on`.

**What worked without a compiler change**

- The public JVM signatures are identical to the Java classes', checked with `javap`:
  `public final class`, a private constructor, `public static` methods, generic bounds.
- `static def sum[T: Numeric](nums: Iterable[T]): T` compiles to the same
  `sum(Iterable, Numeric)` the Java class declared by hand with `@Dictionary`.
- Java varargs (`String::format`), `StringBuilder` overloads, `Char` comparisons, unsigned
  `Long` arithmetic and `select` on a `Long` all behave as in Java.
- Every existing test passes unchanged, apart from the two source scans below.

**Gaps found**

| # | Gap | Effect | Workaround used |
|---|---|---|---|
| 1 | The compiler cannot name an Onion-written class at its own compile time (`classOf[onion.Stats]`). | The Scala build runs before the Onion build. | Look the class up by name at run time. Solved in step 3: the stage 0 build lets Scala and Java name the class directly. |
| 2 | A context-bound method emits a helper, `sum$default$2$onion$Stats`, that is public and not marked synthetic. | Java reflection and Java callers see it as a member. | Fixed later: the helper is now synthetic. |
| 3 | The effect table needs a hand-written row for an Onion-written class. | The effects could be inferred from the source instead. | Keep the `onion.Format#*=pure` rows. |
| 4 | Tests located stdlib classes by scanning `src/main/java/onion/*.java`. | A ported class looked deleted. | The scan now also reads `src/main/onion/onion/*.on` with `module onion`. |

**Speed**

No measurable difference. Measured on the same JVM, after warm-up, with the Java and
Onion class files swapped on the classpath:

| Workload | Java | Onion |
|---|---|---|
| `Format::integer` + `bytes` + `duration`, 300,000 rounds | about 172 ms | about 180 ms |
| `Stats::average` + `median` + `stddev` + `sum` on 1,000 `Int`s, 20,000 rounds | about 306 ms | about 296 ms |

## Step 2 findings

`onion.Hash`, `onion.Text`, `onion.Assert` and `onion.OnionMath` are now Onion sources.
Their output is byte-identical to the Java classes' on a differential script, error messages included.

**Porting order**

At the time, a Java class could not call an Onion-written class: `javac` ran before the
Onion build. `Codec` was written and passed the same differential test, but had to wait:
`Http.decodeUrl` calls `Codec.urlDecode`. Step 3 removed the limit, and `Codec` moved with it.

**Gaps found**

| # | Gap | Effect | Workaround used |
|---|---|---|---|
| 5 | A null check does not narrow a `var`: after `if common == null { ... } else { common.length() }` the else branch is still E0070. | Java code that starts a local at `null` and fills it in a loop does not port line for line. | A non-null `var` plus a `Boolean` flag. Fixed later: a branch that reassigns the `var` keeps the narrowing up to the reassignment. |
| 6 | `type` is a reserved word. | `val type = ...` is a syntax error; the hint names the backtick escape. | Renamed the local. |
| 7 | Overload resolution picks an inaccessible member: `new AssertionError(message)` chooses the private `AssertionError(String)` and fails with E0013. | Java skips the private constructor and takes the public `AssertionError(Object)`. | Fixed later: `new` resolves among accessible constructors first, as a method call does. |
| 8 | A class cannot be declared inside a class. | `Args` (its result type is `Args.Parsed`) and other classes with nested types cannot keep their JVM names. | Not ported yet. Fixed later: a class, record or enum body may declare types; usable once the stage 0 pin has it. |
| 9 | The runtime error report took a standard-library frame for the user's own when its file was `.on`. | A failed `Assert::isTrue` was reported at a line of `Assert.on`. | Fixed here: `onion.*` frames are never the user's. |
| 10 | A parameter typed `String` warns on a literal `null` (W0012); the Java class took it silently. | `Codec::base64Encode(null)` started to warn after the port. | Declare a parameter that handles `null` as `T?`. A nullable variable is then accepted too, which the Java class refused (E0005). |
| 11 | A method whose first parameter is `T?` was not offered as a method on `T`. | `"x".base64Encode()` stopped compiling once the parameter became `String?`. | Fixed here: the receiver is matched against `T`. |
| 12 | A `T?` value cannot be passed to a Java parameter, even one that takes `null`. | `Defect::at(origin, ...)` with a `null` origin does not port as written. | `origin as Origin`: the cast checks nothing at run time. |
| 13 | No package-private members: `internal` compiles to a public JVM member, and Onion cannot call a package-private Java method. | `Scalars::integral` and `isStrictDecimal`, shared inside the library, had to become public. `Strings` calls the public `Regex::split` instead of the shared helper. | The two are now documented public methods. Fixed later: an `internal` member is package-private, and a module reads the package-private Java members of its package. Usable in `src/main/onion` once stage 0 has it. |
| 14 | No wildcard types. | `join(List<?>, String)` cannot be written. | `join[T](parts: List[T]?, ...)`: the same erased signature. |

**What worked without a compiler change**

- `static val` in a class compiles to a `static final` field, public or private by its section.
- Overloads by arity, and `Object?` parameters that accept `null`.
- `foreach b: Byte in bytes`, shifts and masks on a `Byte`, `new Int[n]`, and Java's
  `String[]` results (`split`) in `foreach`.
- A nested Java class's static members: `Character.UnicodeScript::of(cp)`.
- `try`/`catch` that rethrows with a cause.

## Step 4 findings

The scanner is now `src/main/onion/onion/compiler/parser/OnionScanner.on`. `OnionLexer`
(Scala) keeps only the lexical state the generated parser switches, and asks the scanner
for each token.

| Check | Result |
|---|---|
| Same tokens as the Scala scanner it replaced | 626,442 inputs, 48.8 million tokens, no difference: every `.on` file in the repository, 12 mutations of each (cuts, insertions, unicode escapes), 200,000 random strings; kinds, images, positions and comment chains, in both lexical states |
| Speed | the same: about 2.9 s for 61 million tokens, either way |
| Stage 0 | 0.170.0 compiles it; the class file is identical to stage 1's |

**How it stays buildable**

- **Token kinds are looked up by image when the class loads** (`<ID>`, `"+="`), never
  named as constants. Stage 0 compiles the file against the *released* parser classes; a
  constant would be read from the wrong table. A new token needs one more lookup line.
- **The stage 1 step runs the stage 0 scanner.** The compiler just built has no scanner of
  its own until stage 1 has compiled one, so it lexes `src/main/onion` with the class
  stage 0 produced. The stage 1 = stage 2 test is what catches a pinned compiler that
  miscompiled it.

**Gaps found**

| # | Gap | Effect | Workaround used |
|---|---|---|---|
| 15 | No ragged array: `new Int[n][]` is a syntax error (`new Int[2][3]` works). | The keyword buckets, of different lengths, could not be `Int[][]`. | One flat `Int[]`: each bucket is a count and its entries. Fixed later: `new Int[n][]` compiles; the scanner can use it once the stage 0 pin has the fix. |
| 16 | No local `def` inside a method (a lambda value works, and may assign the method's locals). | The unicode-escape decoder's two helper functions do not port as written. | Private methods over fields (`dLine`, `dColumn`, ...), to keep the loop free of closures. Fixed since (a `def` in a block is a local function); usable in `src/main/onion` once the pin moves. |
| 17 | A backslash-`u` in a comment is decoded as a unicode escape, as in Java. | A comment that spells the escape breaks the file. | Reworded the comment. |
| 18 | A class cannot read a package-private Java field. | `curLexState` of the generated token manager is one, so the subclass stays in Scala. | `OnionLexer` passes the state in. Fixed later, with gap 13. |
| 19 | A `catch` after a try-with-resources could not use the exception at its declared type: `catch e: IOException { why(e) }` failed to load with VerifyError. | `Archive` passes the caught `IOException` to two helpers. | Fixed here. The helpers take a `Throwable`, so the stage 0 build is valid too. |
| 20 | `volatile` on a field was accepted and dropped. | `Cli` keeps its usage text in a `static volatile` field. | Fixed here. |

**What worked without a compiler change**

- `Char[]` scanning with `chars[i]`, char comparisons and `c - '0'` arithmetic.
- `select c { case '+': ... }` over a `Char`, with `return` in each arm.
- `static val` tables filled by private static methods, in declaration order.
- Reading and writing the public fields of a Java object (`t.beginLine = ...`).

## The parser

The handwritten parser is now `src/main/onion-late/onion/compiler/parser/OnionFastParser.on`.
`OnionParser.scala` keeps what both parsers share and loads the Onion class by name.

| Check | Result |
|---|---|
| Same AST as the JavaCC parser | the parity specs that held the Scala parser to it pass unchanged (1,328 cases) |
| Speed | the same as the Scala parser it replaced: about 115 ms against 110 to 130 ms for 4.7 million characters, warmed up |
| Fixpoint | the complete compiler recompiles the file to the same class files, byte for byte |

**How it is built**

- The parser builds this checkout's AST classes, which no released compiler has. So it
  cannot be a stage 0 source. It is a **late source**: stage 1 compiles it after
  everything else ([the bootstrap](self-hosting-bootstrap.md#late-sources)).
- The compiler that compiles it does not have it yet, and parses with the JavaCC parser.

**Gaps found**

| # | Gap | Effect | Workaround used |
|---|---|---|---|
| 21 | An Onion class could not implement a compiler interface that returns a Scala type: `scala.collection.immutable.List` was loaded twice, as two types (E0000). | `getCollectedErrors()` of the parser. | Fixed here: `scala.` classes are shared like `java.` ones. |
| 22 | Gap 12 again, at scale: a Scala constructor takes `null` for "absent", and a `T?` value cannot be passed to it. | About 60 AST constructor calls. | One `slot(x)` helper per type: a cast from `T?` to `T`. |
| 23 | No `\$` escape in a string. | `"java.util.Map$Entry"` warns (W0013). | `"java.util.Map" + "$" + "Entry"`. |
| 24 | A Scala case class has no defaults from Onion: every argument is written. | Long constructor calls. | Typed `static val` empties (`NO_TYPES`, `NO_ARGS`). |

**What worked without a compiler change**

- `new AST.IfExpression(...)` for a Scala case class, `AST::M_FINAL()` for an object's value.
- A Java token's public fields, and `K::ID` constants in `select` cases.
- A nested class in the parser's body, lambdas passed as `() -> void`, `try`/`finally`.
- `catch e: OnionParser.Fail` for backtracking.

## The syntax-error hints

The rules that turn a syntax error into advice ("use `select`, not `switch`") are now
`SyntaxHintRules.on` and `ControlFlowHintRules.on`, in `src/main/onion`. They read text
only, so stage 0 compiles them. The Scala objects of the same job are four-line wrappers.

| Check | Result |
|---|---|
| Same hints as the Scala rules they replaced | 3.3 million calls, no difference: every token of every `.on` file and of the hint specs' samples, against 21 expected-token lists; 98 of the 107 hints fired |
| Stage 0 | 0.170.0 compiles both files; no warnings |

**Gaps found**

| # | Gap | Effect | Workaround used |
|---|---|---|---|
| 25 | A method's parameter list cannot break across lines. | `classify` takes six parameters on one line. | Fixed after this port (multi-line parameter lists); usable in `src/main/onion` once the pin moves. |
| 26 | No tuple or multiple return. | The masking helper returned a text and a flag. | It fills a `Char[]` and returns the flag. |

**What worked without a compiler change**

- About 90 `static val` patterns as `re"..."` literals, with no escaping.
- `if`/`return` chains in place of Scala's guarded `match`: one rule per `if`, in order.
- A hint as a `List[String]` literal: `[key, m.group(1)]`.

## The SAT solver

Contract checking proves an `ensures` with a small CDCL SAT solver, and replays each
"unsatisfiable" with an independent proof checker. Both are now `SatSolver.on`
(`SatSolver`, `RupCheck`), in `src/main/onion`. `Sat` and `Rup` (Scala) keep their API
and call them.

| Check | Result |
|---|---|
| Same answers as the Scala solver | 60,400 random formulas, no difference: the same model, the same proof clause by clause, the same verdict on a corrupted proof, the same "unknown" at the conflict budget |
| Speed | faster: about 300 ms against 480 ms for 25 hard formulas (150 variables), warmed up |
| Stage 0 | 0.170.0 compiles it; no warnings |

**Gaps found**

| # | Gap | Effect | Workaround used |
|---|---|---|---|
| 27 | No `List[Int]` of primitives. | The trail and watch lists would box every literal. | A small `IntList` class over an `Int[]`; it is why the Onion solver is faster. |

## The rewriting phase

The phase between parsing and typing is now
`src/main/onion-late/onion/compiler/rewrite/OnionRewriting.on`. It desugars `do`
blocks, `case` enums, a record's `from`/`derive!`/`shape` clauses, trait instances,
and the command line of a `main` or a file of `tool`s. It is the first whole phase
in Onion.

- It is a late source, like the parser. The Scala `Rewriting` was its stand-in until the
  seed compiler (`bootstrap/seed/`) took over compiling the late sources; it is now deleted,
  with `-Donion.rewriting`.

| Check | Result |
|---|---|
| Same tree as the Scala phase | the whole suite in `check` mode, 12,013 tests, no difference; `RewritingParitySpec` keeps checking every Onion source in the repository |
| Fixpoint | stage 1 (late sources rewritten by Scala) and stage 2 (by Onion) give identical class files |
| Speed | not slower: about 13 ms against 28 ms for the two late sources (6,600 lines) |

**What Scala still does for it** (`Glue.scala`, about 140 lines): a Java view of a
Scala `List` or `Option`, a `copy` with one field replaced, a list of tuples. All of
it goes when the AST is written in Onion.

**Gaps found**

| # | Gap | Effect | Workaround used |
|---|---|---|---|
| 28 | A Scala `copy` (named arguments with defaults) cannot be called. | Every "same node, one field replaced" needs help. | One Scala helper per copy, in `Glue`. |
| 29 | An override of a Java or Scala method may not return `T?`. | `rewriteBlockExpression`, which passes `null` through, cannot implement the interface method directly. | A public method returning `T` that casts the result of a private one returning `T?`. |
| 30 | `module` is a keyword, so `unit.module()` needs backticks. | A Scala accessor named like a keyword reads oddly. | `` unit.`module`() ``. |

## Tail call optimization

The phase that turns a self-call in tail position into a loop is now
`src/main/onion-late/onion/compiler/optimization/OnionTailCallOptimization.on`.
It is the first part in Onion that works on the typed tree.

- A late source. Its Scala stand-in is deleted, with `-Donion.tco`; the Scala
  `TailCallOptimization` only loads it.
- With `--verbose` it prints the four documented `[TCO]` lines; the Scala phase's
  step-by-step trace is gone.

| Check | Result |
|---|---|
| Same class files as the Scala phase | every compile of the whole suite done both ways: 13,529 compiles, no difference; `TailCallParitySpec` keeps comparing every Onion source in the repository |
| Fixpoint | stage 1 (Scala phase) and stage 2 (Onion phase) give identical class files |

**Gaps found**

| # | Gap | Effect | Workaround used |
|---|---|---|---|
| 31 | A Scala trait that extends a class (`trait ClassType extends Type`) is an interface with no tie to the class. | `method.classType().name()` does not resolve; a `ClassType` is not accepted where a `Type` is wanted. | A cast helper, `asType(objectType)`. |
| 32 | `x is I` narrows `x` to the interface `I` and hides the members of its declared class. | After `if !(owner is ClassType) { return }`, `owner.name()` no longer resolves. | Read what is needed before the check. |

## Mutual recursion optimization

The pass that merges a group of `@TailRecursive` methods into one state machine is now
`OnionMutualRecursionOptimization.on`, with the call graph, the cycle search and the
return sinking it shares with tail call optimization in `TailCallGraph.on`. Both
optimization phases are now in Onion.

- Late sources. The Scala stand-in (`MutualRecursionOptimization` with
  `TailCallGraphAnalysis`, `StronglyConnectedComponents`, `ReturnSinking`) is deleted; the
  Scala `MutualRecursionOptimization` only loads it.
- A group of three or more whose members call several others may number its states in
  another order than the Scala pass: that one follows hash order, this one the order
  of the calls in the source.

| Check | Result |
|---|---|
| Same class files and warnings as the Scala pass | every compile of the whole suite done both ways: 13,526 compiles, no difference |
| Fixpoint | stage 1 and stage 2 give identical class files |

**Gaps found**

| # | Gap | Effect | Workaround used |
|---|---|---|---|
| 33 | `or` is a keyword, so `bitSet.or(other)` needs backticks. | A Java method named like a keyword reads oddly. | `` found.`or`(other) ``. |
| 34 | No way to write a Scala function (`A => B`) or call a method with named arguments. | A walk with a predicate, and a constructor with eleven named arguments, stay in Scala. | `Glue::nodes(body)` gives the nodes as a list; `Glue::stateMachineMethod` builds the method. |


## The AST walks behind typing

The seed builds `OnionAstScans.on`, `CapturedVariableScanner.on`,
`AssignedVariableScanner.on` and `typing/MentionedNames.on` from
`src/main/onion/onion/compiler/` alongside `AST.on`. They can be called
before the late sources have been compiled.

`OnionAstScans.visitChildren` visits the executable children chosen for each
node. For example, the return scan stops at a nested closure. Structural
scans use `AST.parts` to descend through declaration bodies, lists and
pairs. They can inspect all identifiers, even in nested scopes.

| Check | Result |
|---|---|
| Same answers as the Scala walks | `AstScansParitySpec` compares children, closures and captured names at every node of every Onion source in the repository (670 files): no difference |
| Fixpoint | stage 1 and stage 2 give identical class files |

No new gap: the port compiled on the first try. A `select` with one type pattern per
node kind reads like the Scala `match` it replaces.

The same file also holds the check for a `return` in a closure body
(`ReturnNodeDetector`), compared by the same spec.

## Generic signatures

> **Stand-ins deleted.** The Scala stand-ins of every code generation part below are gone,
> and so are their `-Donion.<part>=scala` switches. A missing Onion part is an internal
> error. The sections keep their history.

The JVM `Signature` text of a class, a method and a field (`GenericSignatureEncoder`) is
written in Onion: `src/main/onion-late/onion/compiler/backend/asm/OnionGenericSignatures.on`,
the first part of code generation to move. The Scala stand-in has been removed.

One switch now covers every stand-in: `StandIns.run { ... }` makes the calling thread use
the Scala versions. `TailCallParitySpec` compiles every Onion source in the repository
both ways with it and compares the class files byte for byte.

| # | Gap | Effect | Workaround used |
|---|---|---|---|
| 35 | `internal` is a keyword. | A helper named after the JVM's "internal name" cannot be called `internal`. | Named it `slashed`. |

## The walks over the typed tree

`TermWalk` (the children of a typed node, and "does any node beneath satisfy this"),
`TermContainsTry` (may this operand run a `try`) and `CapturedVariableCollector` (the
outer locals and outer `this` a closure uses) are written in Onion:
`src/main/onion-late/onion/compiler/OnionTermScans.on`. Typing, the optimizations and
code generation all go through them. The Scala stand-ins have been removed.

| Check | Result |
|---|---|
| Same class files as the Scala walks | `TailCallParitySpec` compiles every Onion source in the repository both ways: identical |
| Fixpoint | stage 1 and stage 2 give identical class files |

| # | Gap | Effect | Workaround used |
|---|---|---|---|
| 36 | `record` is a keyword. | A method cannot be called `record`. | Named it `note`. |

## Bridge methods and the `OnionSignature` text

Two more parts of code generation are written in Onion:

- the bridge methods of a class (`BridgeMethodEmitter`):
  `src/main/onion-late/onion/compiler/backend/asm/OnionBridgeMethods.on`. It is the
  first Onion code that writes bytecode, through ASM's `GeneratorAdapter`.
  `-Donion.bridges=scala` forces the Scala stand-in;
- the text of the `OnionSignature` attribute, which records `T?` in a class file: it
  joins `OnionGenericSignatures.on`. Reading the attribute back stays in Scala.

| Check | Result |
|---|---|
| Same class files and error codes as the stand-ins | the whole suite with `-Donion.standins=check`, which compiles every program both ways: no difference |
| Fixpoint | stage 1 and stage 2 give identical class files |

| # | Gap | Effect | Workaround used |
|---|---|---|---|
| 37 | Gap 21 again, for ASM: `org.objectweb.asm.Type` was loaded twice, as the compiler's and as the classpath's, so an Onion class could not implement an interface that takes a `ClassWriter`. | The bridge emitter did not compile. | Fixed here: ASM classes are resolved once, like `scala.` ones. |

## Operators

The bytecode of the unary and binary operators (`TermEmitter`) is written in Onion:
`src/main/onion-late/onion/compiler/backend/asm/OnionOperators.on`. It hands each
operand back to the Scala code generation through a small interface (`TermSink`), so the
emitters can move one at a time. `-Donion.operators=scala` forces the Scala stand-in.

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

| # | Gap | Effect | Workaround used |
|---|---|---|---|
| 38 | A case of a Scala 3 `enum` cannot be named: `Kind::ADD` is not found. | The operator kind cannot be compared with a case. | `select node.kind().toString() { case "ADD": ... }`. |

## Control flow

The bytecode of `if`, the loops, `break`/`continue`, `return`, `synchronized` and `try`
(with catches, `finally` and resources) is written in Onion:
`src/main/onion-late/onion/compiler/backend/asm/OnionControlFlow.on`, replacing
`ControlFlowEmitter`. `-Donion.controlflow=scala` forces the Scala stand-in.

Where the Scala code passed closures around (the `finally` to run on an early exit, the
part of it to keep out of a handler's range), the Onion code has small classes behind
one interface (`FinallyCode`), and one object per `try` being emitted.

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

No new gap.

## Closures

The class behind a lambda (its fields for the captured variables, its constructor, the
method holding the body and the interface method that forwards to it) and the code that
creates an instance are written in Onion:
`src/main/onion-late/onion/compiler/backend/asm/OnionClosures.on`, replacing
`ClosureCodegen`. `-Donion.closures=scala` forces the Scala stand-in.

The Onion code asks the class being generated for five things through one interface
(`ClosureHost`): the next closure number, a place to put the class file, and the code of
a body, of a captured variable and of the "has a return" question.

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

No new gap. `self` joined the list of names a port must avoid: it is reserved (E0117).

## Arrays, literals and casts

The bytecode of the terms that build or take apart a value is written in Onion:
`src/main/onion-late/onion/compiler/backend/asm/OnionValues.on`. It covers array access
and creation, list and map literals, `as`, `is`, `!!` and a sequence of terms.
`-Donion.values=scala` forces the Scala stand-in, which stays in
`AsmCodeGenerationVisitor`.

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

No new gap.

## Calls, `new` and field access

The bytecode of method calls (instance, static, `super`, `?.`), of `new` and of field
reads and writes is written in Onion:
`src/main/onion-late/onion/compiler/backend/asm/OnionCalls.on`. It includes the handling
of omitted default arguments and of an argument that runs its own `try`.
`-Donion.calls=scala` forces the Scala stand-in, which stays in
`AsmCodeGenerationVisitor`.

The Onion code asks the class being generated for a few things through one interface
(`CallHost`): converting a value to a parameter's type, and the accessor a closure must
call for a protected member.

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

No new gap. One thing to know: a Scala trait that extends a class (`ClassType`) does not
show Onion the members it inherits from it (`name`), so the port reads them through the
class (`Type`).

## Locals, and the methods written for records and enums

Two more parts of code generation are written in Onion:

- `OnionLocals.on`: reading and writing a local variable, whether it is a parameter, a
  slot, a box shared with a closure or a field of the closure.
  `-Donion.locals=scala` forces the Scala stand-in.
- `OnionRecordMethods.on`: the bodies of a record's `equals`, `hashCode`, `toString` and
  `copy`, and of an enum's `values` and `valueOf`.
  `-Donion.recordmethods=scala` forces the Scala stand-in.

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

No new gap.

The check itself had a hole, closed here. The classes of one compilation are generated on
several threads, and `StandIns.run` is a per-thread switch: a worker thread did not see
it, so for a program of two or more classes the "stand-in" compilation used the Onion
parts on those threads. A worker now inherits the switch. The whole suite was run again
with the corrected check, over every part ported so far: no difference.

## Constructors, methods and the static initializer

The members of a class are written by Onion code:
`src/main/onion-late/onion/compiler/backend/asm/OnionMembers.on`. For a method that is
its header, the attributes a later compilation reads back (parameter names, nullability,
contract clauses), its locals, its body or the code written for a body-less method, the
default return and the LocalVariableTable. For a constructor it includes the call to the
superclass's constructor. `-Donion.members=scala` forces the Scala stand-in, which stays
in `AsmCodeGeneration`.

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

No new gap.

## The class file

A whole class file is put together by Onion code:
`src/main/onion-late/onion/compiler/backend/asm/OnionClasses.on`. That is the header, the
InnerClasses entries, a record's component annotation, the fields, the members (through
`OnionMembers`), the accessors closures need and the nest members.
`-Donion.classes=scala` forces the Scala stand-in, `AsmCodeGeneration.generateClass`.

With this, every instruction and attribute of a class file an Onion program compiles to
is written by Onion code. What stays in Scala in the backend is bookkeeping: which
classes to generate and on which thread, the per-class state, the operand-stack tracker
and the table of local slots.

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

No new gap.

## Typing: the first small checks

The first parts of type checking are written in Onion:
`src/main/onion-late/onion/compiler/typing/OnionTypingChecks.on`.

- Whether a statement never completes normally (the missing-return rule, E0067).
- Whether an integer literal fits a Byte, Short or Char target.
- The name a type-class instance is looked up by.

The Scala stand-ins (`StatementReachability`, `ConstantNarrowing`, `TraitInstanceKeys`)
have been removed.

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

No new gap.

## Typing: the relations between two types

The rules that decide whether a value of one type may go where another is wanted are
written in Onion: `src/main/onion-late/onion/compiler/typing/OnionTypeRelations.on`.
They cover boxing and unboxing, the invariance of type arguments, wildcards, nullable
types, and what a class's own view of an interface rules out (`Comparable[String]` for
an `Int`). `-Donion.typerelations=scala` forces the Scala stand-in, `TypeRelations`.

Where the Scala code matched on a pair of types at once, the Onion code asks one
question at a time and returns early; the order of the questions is the order of the
cases.

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

No new gap.

## Typing: substituting type variables

The substitution of type variables by types, which every use of a generic class or method
goes through, is written in Onion:
`src/main/onion-late/onion/compiler/typing/OnionTypeSubstitution.on`. It covers the
substitution a receiver's type gives (`List[String]`: `T -> String`), the one a member
inherited through `extends` clauses is read under, and applying a substitution to a type.
`-Donion.typesubstitution=scala` forces the Scala stand-in, `TypeSubstitution`.

A substitution is still a Scala immutable map, since all of typing passes it around; the
Onion code reads and builds one through `TypingGlue`.

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

No new gap.

## Typing: the join of two types

The least upper bound of two types (the type of an `if` with two branches, of a list
literal's elements) and a handful of questions about one type are written in Onion:
`src/main/onion-late/onion/compiler/typing/OnionTypeJoins.on`. That includes the nearest
common ancestor of two classes, the join of `null` with a reference type, of a primitive
with a reference, and of a type variable through its bound.
`-Donion.typejoins=scala` forces the Scala stand-in, `TypeCheckingHelpers`.

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

One thing met: a `var` assigned in a loop is not narrowed by a later `== null` return, so
the port casts where it reads it. Small enough to live with for now.

## Typing: how a class sees its supertypes

A class fixes the type arguments of what it extends: `class Names extends ArrayList[String]`
is a `List[String]`. Collecting those views, and three things that read them, are written
in Onion: `src/main/onion-late/onion/compiler/typing/OnionTypeViews.on`.

- the interface that declares a lambda target's method (`UnaryOperator[String]` ->
  `Function[String, String]`);
- the type arguments of a class matched out of a scrutinee (`Some` out of an `Opt[Int]` is
  a `Some[Int]`);
- a method's argument types under a substitution.

`-Donion.typeviews=scala` forces the Scala stand-ins (`AppliedTypeViews`,
`FunctionalInterfaces`, `TypeSubst`).

The views are still kept in a Scala map, one per class. The Onion code returns them in the
order it meets them and Scala fills the map in that order, so it reads the same either way.

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

No new gap.

## Typing: choosing among overloads

Which method a call means is decided by Onion code:
`src/main/onion-late/onion/compiler/typing/OnionOverloads.on`.

1. Candidates: every method of that name on the receiver and above it.
2. Applicable: those whose parameters take the arguments, with boxing, varargs, default
   values and the method's own type parameters.
3. Most specific: `f(String)` over `f(Object)`; two that tie are both returned (E0006).

`-Donion.overloads=scala` forces the Scala stand-ins (`MethodResolution`,
`MethodResolutionSupport`).

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

One more reserved name met as a method name: `select`.

## Typing: what a condition tells

Reading a condition for the types it narrows is written in Onion:
`src/main/onion-late/onion/compiler/typing/OnionNarrowings.on`. `x is String`, `x != null`,
`x == null`, `&&`, `||` and `!` are covered, with a `var` reported apart from a `val`.
`-Donion.narrowings=scala` forces the Scala stand-in, `TypeNarrowingAnalysis`.

Three small checks joined `OnionTypingChecks.on`: a closure
body that never returns normally, the declared name of a supertype, and a discarded builder
step (W0019).

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

The Scala callers pass functions (`AST.TypeNode => Option[Type]`). The Onion code asks its
questions through a plain interface instead, with null for "nothing".

## Contracts: clause text, overrides and the prover

The contract logic of RFC #2557 is written in Onion:
`src/main/onion-late/onion/compiler/contracts/OnionContracts.on`.

| Part | What it does |
|---|---|
| Clause text | `n >= old(n)` as a guard's message, and as the text a class file stores |
| Effective contract | an override's `requires` and `ensures`, built from both sides |
| Prover | runs a body on symbolic 32-bit words and asks the solver whether a `history` or `ensures` can fail |
| Circuit | the bit-vector gates the prover builds, as clauses for the solver |

The Scala stand-ins (`ExpressionText`, `ContractText`, `EffectiveContract`, `HistoryProver`)
have been removed.

The prover numbers the solver's variables in the stand-in's order, so both find the same
counterexample, values included. Under `-Donion.standins=check` each answer is also held to
the stand-in's: a counterexample only reaches a message, which the class files do not show.

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |
| Same text, proof and counterexample | `ContractLogicParitySpec`: every expression and class in the repository's Onion sources, and 272 generated classes |

More reserved names met as method names: `and`, `or`, `const`.

## Reading library classes

Reading the classes a program uses but does not define is written in Onion:
`src/main/onion-late/onion/compiler/environment/OnionClassReading.on`.

| Part | What it does |
|---|---|
| Class files | finds a class file or a package on the classpath, and keeps the bytes |
| Signatures | reads a generic `Signature` attribute, or a reflected generic type, into the checker's types |
| Bridges | drops a compiler-made bridge method (#2708) but keeps a visibility bridge (#2837) |
| Onion facts | parameter names, `T?` and dictionary marks, and `@onion.Contract` clauses in a class file |

The Scala stand-ins in `ClassFileTable`, `AsmRefs`, `ReflectionRefs` and `BridgeMethods`
have been removed. The member objects (`AsmMethodRef` and the like) stay in
Scala: they implement Scala traits with lazy members, and ask the Onion code for each fact.

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |
| Same view of every class | `ClassReadingParitySpec`: 564 JDK and runtime classes read both ways, members and generic types compared |

Two gaps met, both worked around:

- `ClassType` is a Scala trait over a class, so Onion does not see it as a `Type`; a cast helper does.
- `Class.getSuperclass()` is typed `Class[? super T]`, which does not fit a `Class[?]?` variable.

Later typing ports are described in [self-hosting-typing.md](self-hosting-typing.md) and
[self-hosting-declarations.md](self-hosting-declarations.md), the compiler's small helpers in
[self-hosting-helpers.md](self-hosting-helpers.md).

## Typing: the checks a class gets once its members are known

Overriding, erasure collisions, unimplemented abstract methods, conflicting interface
defaults and unreachable `catch` clauses are checked by Onion code:
`src/main/onion-late/onion/compiler/typing/OnionDuplicationChecks.on` (E0037, E0039, E0067,
E0068, E0083, E0104, E0116, W0030). `-Donion.duplicationchecks=scala` forces the Scala
stand-in, `DuplicationChecks`. The Onion code reaches the typing in progress through
`DuplicationHost`, a small Scala class.

`-Donion.standins=check` now compares every error and warning in full (position, code and
text), not only the error codes. That found three differences, none from a port: the
order of two tied overloads depended on what the same process had compiled before. Both
places now break the tie in a fixed order.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

## What the build runs

The code that runs a program's predicates and replays is written in Onion:
`src/main/onion-late/onion/compiler/verification/OnionBuildRunning.on`.

| Part | What it does |
|---|---|
| Predicates | finds each `static def p(...): Boolean ensures result`, runs it once or on every sample, and says why it failed (E0113) |
| History replay | sets the fields to the solver's counterexample, calls the method, and checks the history (E0112) |
| Shape round-trip | `parse(print(v))` for each sample a `Shape` can print (E0114) |

The Scala stand-ins (the bodies of `ClosedPredicatePhase`, `HistoryReproPhase` and
`ShapeContractPhase`) have been removed. What may run, and how long the build waits,
stays in Scala (`BuildRun`): it asks the effect inference, which is not ported yet.

The choice is made on the compiling thread, before the run starts its own thread, so a
compilation with the stand-ins never runs the Onion code there.

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |
| Same finding, message included | under `-Donion.standins=check` each finding is also held to the stand-in's |

## Typing: whether a value fits a slot

The structural part of assignability is Onion code:
`src/main/onion-late/onion/compiler/typing/OnionAssignability.on`. It decides whether a
type fits another without a conversion (applied types, arrays, nullability, type variables
and their bounds), whether an argument fits a type-variable slot, and whether a lambda's
result type is still open. `-Donion.assignability=scala` forces the Scala stand-in, the
bodies kept in `AssignabilitySupport`.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |

## Effects: the walk over a body and the operands of `--plan`

Effect inference (issue #356) reads each body through a walk now written in Onion:
`src/main/onion-late/onion/compiler/effects/OnionEffectWalk.on`.

| Part | What it does |
|---|---|
| Effect walk | every library call's effects, the program methods a body calls, each call site with its line, writes to memory (`mutate`), and the overrides library code can call back |
| Operand reader | `OnionStaticOperands.on`: the literal path, host, command line or variable name `--plan` shows for a call |
| Tool operands | `OnionToolOperands.on`: visits every body a `tool` reaches and gathers those operands, per effect |
| Fixed point | `OnionEffectFixpoint.on`: walks every body (choosing the walk for a method, a constructor or a static initializer), joins the effects through the program's calls, and finds the methods library code can call back |
| Table parser | `OnionEffectTableReader.on`: the `Class#method=effects` lines of the built-in table and of a library's |
| Text | `OnionEffectText.on`: an effect set as `--effects` prints it, and the `staticOperands` part of `--contract` |
| Library tables | `OnionEffectLibraries.on`: the classpath entries to look in, reading a jar's table, its problems (W0017), and the classes it may not classify (W0018) |

The Scala stand-ins are gone (2026-12-21): the seed compiler (stage 0) builds these late
sources, so every compiler has them, and a build without one is an internal error. Still in
Scala, because Scala code still names them (a late source cannot be named from Scala):
the `Effect` values, the effect table's data, the case classes the callers read, and thin
facades that turn Scala collections into Java ones. They move once their Scala callers
(`Typing`, the contract passes, `BuildRun`) have.

Before the stand-ins went, each part was held to its Scala version:

| Check | Result |
|---|---|
| Same class files and error codes as the stand-in | the whole suite with `-Donion.standins=check`: no difference |
| Same effects, callees and call sites | `EffectWalkParitySpec`: every body of every program in `run/`, `src/test/run` and `src/main/onion`, with and without call-backs |
| Same answer from each part | `-Donion.standins=check` compared each walk, operand, table, fixed point and text, since most of them reach only a diagnostic or `--plan` |

One more reserved name met as a method name: `is`.

## Semantic error messages

The text of every semantic error is written in Onion:
`src/main/onion-late/onion/compiler/OnionSemanticMessages.on`. That is the message for each
error code, filled from the items its report site passes, and the hint lines under it:
"did you mean", the signatures of the same-named methods, the null-safety advice, the
library class a bare call belongs to, and the rest.

- About 90 errors share one table: a message key and how each argument is read from the
  items (`s1` a string, `t0` a type, `T2` a type list, ...).
- The errors with their own hints (`E0000`, `E0002`, `E0003`, `E0005`, `E0006`, `E0021`, ...)
  have their own functions.
- `SemanticErrorReporter` keeps the bookkeeping: the list of errors, duplicates, the cap,
  the class and method being compiled. The Scala stand-in and `-Donion.messages` are
  deleted.

| Check | Result |
|---|---|
| Same class files, error codes and messages as the stand-in | the whole suite with `-Donion.standins=check` |

One gap met: on a value typed `Object` (not `Object?`), Onion's `==` calls `equals`, so
`items[2] == "write"` throws when the item is null. The messages compare items through
`java.util.Objects::equals`.

## How a diagnostic reads on the console

How an error, a warning and a typed class read is written in Onion:
`src/main/onion-late/onion/compiler/diagnostics/OnionDiagnosticText.on`.

- An error: `file:line:col: [code] message`, the quoted source line (tabs expanded to the
  parser's column model, UTF-8 first, then the platform charset) and `^`/`~~~` under the span.
- A warning: `[code] file:line:col: warning: message`.
- A class of `--dump-typed-ast`: its header, fields and methods.

`DiagnosticRenderer` keeps the printing. `-Donion.diagnostictext` is deleted, and the
compiler always uses the Onion text. The old Scala bodies stay only for
`DiagnosticTextParitySpec`, and go with it.

| Check | Result |
|---|---|
| Same text as the stand-in | `DiagnosticTextParitySpec`: tabs, UTF-8 and Shift_JIS lines, unreadable files, spans, and every program in `run/` |
| Same text over the suite | the whole suite with `-Donion.standins=check`: no difference |

No new gap.

## `onion fmt` and `onion migrate`

Both tools' logic is written in Onion:

- `src/main/onion-late/onion/tools/format/OnionSourceFormatting.on`: the formatter behind
  `onion fmt` and the language server's format-on-save, plus the token signature that proves a
  format changed only whitespace.
- `src/main/onion-late/onion/tools/migrate/OnionMigrationRules.on` and
  `OnionMigrateCommand.on`: all of `onion migrate`, the rewrite rules (`ret` → `yield`,
  `self` → `this`, `OnionMath::randomInt` → `Rand::nextInt`, `FunctionN[...]` → an arrow,
  `law`/`example` → a contract predicate) and the command that decides by compiling which
  rewrites to keep.

Neither tool runs while the compiler builds its late sources, so nothing stands in for them:
the Scala rules were held to the Onion ones over the whole suite with
`-Donion.standins=check` (#3692) and then deleted. What is left in Scala is how the CLI
reaches them (`OnionFormatter`, `MigrateCommand`) and one call into the compiler
(`MigrateGlue.check`); `OnionFormatter` also keeps the record of why the formatter's rules
are what they are.

| Check | Result |
|---|---|
| Same answers as the Scala rules, before they were deleted | #3692: parity specs over every Onion source in the repository, and the whole suite with `-Donion.standins=check` |
| Behaviour | `OnionFormatterSpec`, `FormatCommandSpec`, `LspFormattingSpec`, `MigrateCommandSpec`, `OneRandomIntSpec` |

No new gap.
