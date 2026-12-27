### Fixed

- **A type error inside an argument is always reported.**
  - Before: `f(f(if c { val n: Int = "s"; 1 } else { 2 }))` compiled without a message.
  - Now: E0000 points at the line, however deep the call is nested. Code that hid such an error stops compiling.
- **`"a" == f()` is E0001 when `f` returns nothing.** It was an internal compiler error.
- **A bare `return` where a value is due says which type is missing.** The message said that the method cannot return a value.
- **A generic call that only throws can be a branch or a default value.** `if c { 1 } else { (do[Option] { ... yield (throw e) }).get() }` failed with a `VerifyError`.
