### Breaking

- **`Colls::` is gone. Call the method on the value.**
  - Before: `Colls::map(xs, f)`, `Colls::listOf(1, 2)`. Now: E0003; write `xs.map(f)`, `[1, 2]`.
  - The table of replacements is in `docs/migration/pre-1.0.md`.
