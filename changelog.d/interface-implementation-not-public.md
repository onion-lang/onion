### Fixed

- **A `protected` or `internal` method that implements an interface's method is a compile error, E0128.**
  - Before: the program compiled, and a call through the interface threw `IllegalAccessError`.
  - Now: the error is at the method. Make it public.
