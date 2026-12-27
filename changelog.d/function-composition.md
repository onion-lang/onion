### Added

- **`f.andThen(g)` and `f.compose(g)` join two functions.** `xs.map(trim.andThen(parse))` runs `trim`, then `parse`.
- **`users.join(", ") { u -> u.name() }`** joins what the function gives for each element.

### Fixed

- **`val n: Int? = firstOf { null }` compiles.** Before: E0000, the lambda was taken to give an `Object`.
- **Two extension blocks for different function types work together**, such as `(Int -> Int)` and `(String -> Boolean)`. Before: E0102.
- **`new Ex.Bin(1, 2) match { case Bin(l, r) => .. }` finds `Bin`.** Before: E0003, when the value's type was the case itself.
