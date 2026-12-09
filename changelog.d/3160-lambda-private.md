### Fixed

- **`foo { v -> v }` calls the accessible overload when the superclass also has a private one.**
  - Before: E0013 on the inherited private overload.
  - Now: the public overload is chosen, as for a positional call.
