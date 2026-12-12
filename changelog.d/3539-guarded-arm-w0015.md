### Fixed

- **A guarded `select` arm (`case k when k > 2: f(k)`) into an `Int` no longer warns W0015.**
  - Before: a false "possible NullPointerException" warning, though the same arm without `when` was silent.
  - Now: guarded arms are checked like other arms; a Java value such as `m.get(k)` still warns.
