### Breaking

- **`pick(1)` calls `pick(a: Int)`, not `pick(a: Int, b: Int = 2)`.** The overload that needs no default comes first, as in
  Java, Kotlin and Scala. It holds for functions, methods and an inherited `pick(a)`. For the other one, write `pick(1, 2)`.
- **A lambda for an interface with two methods to write is always E0005.** When one of the two was inherited, it compiled,
  and calling that one threw `AbstractMethodError`. Write `new B { ... }`, as the hint shows.

### Fixed

- **`pick(a = 1)` is no longer ambiguous (E0006)** beside a `pick(a: Int, b: Int = 2)`.
