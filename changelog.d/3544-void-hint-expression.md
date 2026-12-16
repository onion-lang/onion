### Fixed

- **The "no value" hint for `val x = if c { println(1) } else { ... }` no longer calls the `if` a call.**
  - Before: `hint: this call returns no value (void)`, with the caret under `if`.
  - Now: `hint: this expression has no value (void)`, suggesting each branch end in a value. A call keeps the old wording.
