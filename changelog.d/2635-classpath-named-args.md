### Fixed

- **A method of a class read from a class file takes named arguments.**
  - Before: `c.total(y = 2, x = 3)` on a precompiled Onion class was an error (parameters were `arg0`, `arg1`).
  - Now: Onion writes the parameter names (`MethodParameters`) and the reader uses them. A constructor of such a class still takes positional arguments only.
