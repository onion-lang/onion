### Fixed

- **`println(args)` prints `[x, y]`, not `[Ljava.lang.String;@68dc098b`.**
  - Applies to `println`/`print` of any array (`"a,b".split(",")`, `new Int[3]`).
  - String interpolation (`"#{arr}"`) is unchanged for now.
