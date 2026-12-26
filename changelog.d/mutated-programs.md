### Added

- **`case P(n: Int) =>` and `n match { case k: Int => ... }` compile.** A type pattern takes a primitive too.

### Fixed

- **`price * 2` works when `times` takes a `Double`.** The class compiled and the JVM refused it, or the compiler
  stopped with I0000. The same goes for `plus(n: Long)`, `m[1]`, and Java's `DayOfWeek::MONDAY + 1`.
- **Deeply nested calls compile at once.** 14 nested calls with a mistake inside took half a minute, and 30 nested `Math::max` calls never ended.
- **`t[1L]` and `new Int[2L]` are E0000.** They compiled, and the program stopped with a `VerifyError`.
- **`3 match { case P(n) => ... }` and `case n: Long` for an `Int` are E0000** instead of a `VerifyError`.
- **`f(a, return)` in a `try` with resources runs.** The JVM refused the class.
- **`return` in the arguments of `extends Base(...)` is E0020** instead of a `VerifyError`.
- **These no longer end in an internal error (I0000):**
  - `foreach` over something that cannot be looped over;
  - `x ?: call()` where the call returns `void`;
  - `throw` as an element of a list or an argument of `fold`.

### Changed

- **Using a `void` call as a value says so.** The hint asks to call it as a statement of its own.
- **More forms of other languages get a hint:** `0..10 step 2`, `10 downTo 0`, `0 until 9`, `return x if c`, `val (a, b): T = ...`.
