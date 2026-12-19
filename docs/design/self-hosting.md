# Self-hosting — plan and findings

Status: **in progress.** Step 1 is done, step 2 has started; steps 3-4 are not started.

The goal is to write more of Onion in Onion: first the standard library, then the
compiler itself.

## Where we are

| Part | Written in | Size |
|---|---|---|
| Compiler | Scala | about 72,000 lines |
| Standard library | Java | about 14,400 lines |
| Standard library | Onion | `Format`, `Stats`, `Hash`, `Text`, `Assert`, `OnionMath`, the prelude, `Fraction`, `Vec2` |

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
| 5 | A null check does not narrow a `var`: after `if common == null { ... } else { common.length() }` the else branch is still E0070. | Java code that starts a local at `null` and fills it in a loop does not port line for line. | A non-null `var` plus a `Boolean` flag. |
| 6 | `type` is a reserved word. | `val type = ...` is a syntax error; the hint names the backtick escape. | Renamed the local. |
| 7 | Overload resolution picks an inaccessible member: `new AssertionError(message)` chooses the private `AssertionError(String)` and fails with E0013. | Java skips the private constructor and takes the public `AssertionError(Object)`. | Fixed later: `new` resolves among accessible constructors first, as a method call does. |
| 8 | A class cannot be declared inside a class. | `Args` (its result type is `Args.Parsed`) and other classes with nested types cannot keep their JVM names. | Not ported yet. |
| 9 | The runtime error report took a standard-library frame for the user's own when its file was `.on`. | A failed `Assert::isTrue` was reported at a line of `Assert.on`. | Fixed here: `onion.*` frames are never the user's. |
| 10 | A parameter typed `String` warns on a literal `null` (W0012); the Java class took it silently. | `Codec::base64Encode(null)` started to warn after the port. | Declare a parameter that handles `null` as `T?`. A nullable variable is then accepted too, which the Java class refused (E0005). |
| 11 | A method whose first parameter is `T?` was not offered as a method on `T`. | `"x".base64Encode()` stopped compiling once the parameter became `String?`. | Fixed here: the receiver is matched against `T`. |
| 12 | A `T?` value cannot be passed to a Java parameter, even one that takes `null`. | `Defect::at(origin, ...)` with a `null` origin does not port as written. | `origin as Origin`: the cast checks nothing at run time. |
| 13 | No package-private members: `internal` compiles to a public JVM member, and Onion cannot call a package-private Java method. | `Scalars::integral` and `isStrictDecimal`, shared inside the library, had to become public. `Strings` calls the public `Regex::split` instead of the shared helper. | The two are now documented public methods. |
| 14 | No wildcard types. | `join(List<?>, String)` cannot be written. | `join[T](parts: List[T]?, ...)`: the same erased signature. |

**What worked without a compiler change**

- `static val` in a class compiles to a `static final` field, public or private by its section.
- Overloads by arity, and `Object?` parameters that accept `null`.
- `foreach b: Byte in bytes`, shifts and masks on a `Byte`, `new Int[n]`, and Java's
  `String[]` results (`split`) in `foreach`.
- A nested Java class's static members: `Character.UnicodeScript::of(cp)`.
- `try`/`catch` that rethrows with a cause.
