### Breaking

- **`sumBy` returns the selector's type, as `sum` does.**
  - Before: `[1, 2].sumBy { x -> x }` was `3.0`, and a `Long` total above 2^53 was rounded.
  - Now: `3`, an `Int`, and a `Long` total is exact. `xs.sumBy { … } / n` divides as integers: write `xs.averageBy { … }` for a mean, or `(xs.sumBy { … } as Double) / n` (`docs/migration/pre-1.0.md`).
