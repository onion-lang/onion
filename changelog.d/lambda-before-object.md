### Breaking

- **A lambda goes to a functional interface before an `Object`, as in Java.** Spring's `registerBean(Greeter::class, () -> new Greeter())` works.
  - Before: with `f(x: Object)` and `f(x: Supplier[String])`, `f(() -> "a")` called the first.
  - Now: it calls the second. Write `f((() -> "a") as Object)` for the other.

### Fixed

- **A lambda goes to a Java interface when the `T...` after it is left out.** With `f(x: Supplier[String], rest: Object...)`, `f(() -> "a")` was E0005.
