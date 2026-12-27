### Fixed

- **`shapes[name] ?: new Circle(1)` runs when `Shape` and `Circle` are classes of the same program.** It compiled, and the program then stopped at once with a `VerifyError`.
