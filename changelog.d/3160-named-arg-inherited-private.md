### Fixed

- **`foo(x = 1)` calls the public `foo(Object)` when the superclass also has a private `foo(Int)`.**
  - Before: E0013 on the private overload.
  - Now: the accessible overload is chosen, as for a positional call.
  - Still open in #3160: the untyped trailing lambda, the two-argument ambiguity and the top-level `log` shapes.
