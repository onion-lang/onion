### Added

- **A `def` inside a method declares a local function.**
  - `def fact(k: Int): Int { ... }` in a block sees the locals around it and may call itself.
  - It is a function value: pass it on as `(Int) -> Int`. No default values or varargs.

### Fixed

- **A lambda stored in a local can call itself by name.**
  - Before: `fact = (k: Int) -> { ... fact(k - 1) ... }` failed at run time with a null function.
  - Now: the call reaches the lambda.
