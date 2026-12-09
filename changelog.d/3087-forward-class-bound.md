### Fixed

- **A class that meets a bound compiles when it is declared below the code that names it.**
  - Before: `def f[U extends Box[MyNum2]]`, a `Box[MyNum2]` field or `extends Box[MyNum2]` was E0000 when `MyNum2 extends Number` came later in the file.
  - Now: declaration order no longer matters.
