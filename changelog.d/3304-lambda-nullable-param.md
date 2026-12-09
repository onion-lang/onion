### Added

- **`(k, v: Int?) -> ...` takes the `null` Java passes, as in `m.compute("b", (k, v: Int?) -> ...)`.**
  - Before: E0005. An un-annotated parameter still unboxes, so `removeIf(x -> x > 3)` is unchanged.
