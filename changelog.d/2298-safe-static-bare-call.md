### Fixed

- **`c?.greet` on a static method is a compile error, as `c?.greet()` already is.**
  - Before: it compiled, then failed at run time with `IncompatibleClassChangeError`.
  - Now: the compiler rejects it.
