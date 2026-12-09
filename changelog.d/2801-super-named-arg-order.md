### Fixed

- **`class B extends A(b = f(), a = g())` runs `f()` before `g()`.**
  - Before: arguments ran in the parameter order of `A`.
  - Now: they run as written, like `new A(b = f(), a = g())`.
