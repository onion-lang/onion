### Fixed

- **`new Pair(rows, [])` says how to go on.** The error (E0066) names the type parameters and shows the form
  `new Pair[A, B](...)`; an empty `[]` does not say what it holds.
