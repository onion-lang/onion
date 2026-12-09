### Fixed

- **The E0006 for two overloads in different `extension` blocks now suggests only the fix that applies: rename one.**
  - Before: it also advised an exact-type argument (`5L`) and a typed `Callable` lambda, which change nothing there.
  - Now: only the rename hint, in English and Japanese.
