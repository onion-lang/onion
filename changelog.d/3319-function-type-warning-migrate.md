### Added

- **`Function1[A, B]` in a type position warns W0033; `onion migrate` rewrites it as an arrow.**
  - `Function0[R]` → `() -> R`, `Function2[A, B, R]` → `(A, B) -> R`, `Function1[A, B]?` → `(A -> B)?`.
  - `--Wno W0033` silences it. Not reported for `onion.Function1[...]` or in an `import`.
