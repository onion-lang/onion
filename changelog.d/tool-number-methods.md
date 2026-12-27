### Fixed

- **A `tool` may call `d.round()`, `n.abs()`, `xs.average()` and the other methods of numbers.** They counted as `unknown`, so the tool got E0077.
