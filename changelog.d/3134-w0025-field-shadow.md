### Fixed

- **W0025 is reported when an override reads a field named like the base's parameter.**
  - Before: `override def f(x: Int): Int { return k }` got no warning if the base was `f(k: Int) ... ensures result >= 0` and `k` was also a field.
  - Now: the warning appears, as it does when the field has another name.
