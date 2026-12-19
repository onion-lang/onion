# Self-hosting — plan and findings

Status: **in progress.** Step 1 is done; steps 2-4 are not started.

The goal is to write more of Onion in Onion: first the standard library, then the
compiler itself.

## Where we are

| Part | Written in | Size |
|---|---|---|
| Compiler | Scala | about 72,000 lines |
| Standard library | Java | about 14,400 lines |
| Standard library | Onion | `Format`, `Stats`, the prelude, `Fraction`, `Vec2` |

The build already has the hook this needs: it compiles `src/main/onion` with the compiler
it has just built and ships the class files in `onion.jar`.

## Plan

1. **Pilot port and gap list.** Rewrite two small pure classes in Onion, with the same
   public API and the same tests. Record what could not be written. *(Done: this page.)*
2. **Port the standard library in stages.** Pure classes first (`Text`, `Codec`, `Hash`,
   `Scalars`, `OnionMath`, `Strings`, `Colls`), then the ones that wrap I/O. Fix the
   compiler gaps the ports find.
3. **Design the bootstrap (RFC).** A compiler part written in Onion needs an earlier
   compiler to build it. Decide the stages: a released `onion.jar` as stage 0, and a check
   that stage 1 and stage 2 produce the same output.
4. **Write the first compiler part in Onion.** The lexer is the first candidate: it has
   few dependencies, and a differential test can compare its tokens with the Scala lexer's.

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
| 1 | The compiler cannot name an Onion-written class at its own compile time (`classOf[onion.Stats]`). | The Scala build runs before the Onion build. | Look the class up by name at run time. This is the staging problem step 3 must solve in general. |
| 2 | A context-bound method emits a helper, `sum$default$2$onion$Stats`, that is public and not marked synthetic. | Java reflection and Java callers see it as a member. | Filter `$` names where the stdlib is reflected on. Marking the helper `ACC_SYNTHETIC` is the real fix. |
| 3 | The effect table needs a hand-written row for an Onion-written class. | The effects could be inferred from the source instead. | Keep the `onion.Format#*=pure` rows. |
| 4 | Tests located stdlib classes by scanning `src/main/java/onion/*.java`. | A ported class looked deleted. | The scan now also reads `src/main/onion/onion/*.on` with `module onion`. |

**Speed**

No measurable difference. Measured on the same JVM, after warm-up, with the Java and
Onion class files swapped on the classpath:

| Workload | Java | Onion |
|---|---|---|
| `Format::integer` + `bytes` + `duration`, 300,000 rounds | about 172 ms | about 180 ms |
| `Stats::average` + `median` + `stddev` + `sum` on 1,000 `Int`s, 20,000 rounds | about 306 ms | about 296 ms |
