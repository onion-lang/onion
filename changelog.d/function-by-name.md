### Added

- **A function's name can be passed where a function is expected.** `xs.map(twice)`, `val f: Int -> Int = twice` and `xs.forEach(println)` work. Before, they were E0002, and you wrote `xs.map { x -> twice(x) }`. See [the guide](docs/guide/lambda-expressions.md#passing-a-function-or-method).
