### Fixed

- **E0021's nullable hint matches named arguments to parameters by name (#3132).**
  - Before: `new P(b = s, a = o)` blamed `s` (argument 1) though `b` takes `Object?`.
  - Now: the hint names the parameter the value goes to, or is omitted.
