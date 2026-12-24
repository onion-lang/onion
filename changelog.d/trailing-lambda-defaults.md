### Added

- **`retry(3) { ... }` works when parameters before the lambda have defaults.** With `def retry(times: Int, wait: Int = 100, body: () -> Int)`, you had to write `retry(3, body = () -> ...)`. `retry(times = 3) { ... }` works too; it was E0045. See [the guide](docs/guide/lambda-expressions.md#trailing-lambdas).

### Fixed

- **A named lambda takes its parameter types from the other arguments of a generic function.** `show([1, 2], f = x -> x + 1)` was E0052.
