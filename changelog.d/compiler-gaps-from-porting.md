### Breaking

- **In a field initializer, a plain primary parameter wins over a field of the same name.**
  - Before: `class C(n: Int) extends P(n) { val m: Int = n }` read `n` from a field that `P` declares.
  - Now: it reads the constructor's parameter, as in Scala and Kotlin. Write `this.n` for the field.

### Fixed

- **A constructor can declare `throws`.**
  - Before: `def this(path: String) throws IOException { ... }` was a syntax error.
  - Now: it compiles, and Java callers see the exception. `throws java.io.IOException` works too, on methods as well.
- **A field initializer can read a plain primary parameter.**
  - Before: `class Counter(start: Int) { var n: Int = start }` was E0002.
  - Now: it compiles. A method that reads `start` is still E0002.
- **A lambda in a varargs position converts to the element type.**
  - Before: `runAll(() -> a(), () -> b())` into `tasks: Runnable...` was E0000.
  - Now: each lambda becomes a `Runnable`.
- **A lambda passed to a superclass constructor converts to a Java interface.**
  - Before: `class Job extends Task(() -> run())` into `Task(r: Runnable)` was E0021.
  - Now: it compiles, as `new Task(() -> run())` does.
- **A lambda whose value nobody takes may end in branches without a common type.**
  - Before: `run { try { parse() } catch e: Exception { println(e) } }` was E0000 for a `Runnable` or `() -> void`.
  - Now: it compiles, for `try`, `if` and `select`. A lambda whose result is used still needs a value in every branch.
- **`f as (Int -> Int)` compiles.** A function type may be put in parentheses wherever a type is written.
- **With `--contracts runtime`, a primary constructor checks its invariant after the field initializers.**
  - Before: `class C(val x: Int) { var y: Int = 5; invariant y > 0 }` always failed, because `y` was still 0.
  - Now: the check sees every field's initial value.
- **A `module onion` source compiled together with the prelude can call prelude methods** such as `xs.map { ... }.sort()`.
